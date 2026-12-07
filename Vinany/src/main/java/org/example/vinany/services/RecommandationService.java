package org.example.vinany.services;

import org.example.vinany.dto.RecommandationRequest;
import org.example.vinany.dto.RecommandationResultat;
import org.example.vinany.dto.SimulationRequest;
import org.example.vinany.models.DonneesFacebookBrute;
import org.example.vinany.models.DonneesFacebookEncoded;
import org.example.vinany.repositories.DonneesFacebookBruteRepository;
import org.example.vinany.repositories.DonneesFacebookEncodedRepository;
import org.example.vinany.weka.FacebookInverseOptimizer;
import org.example.vinany.weka.FacebookSuggestionEngine;
import org.example.vinany.weka.FacebookSupportAnalysis;
import org.example.vinany.weka.ModelQuality;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import weka.classifiers.Classifier;
import weka.core.Instances;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.*;

/**
 * Service de recommandation de publications Facebook.
 *
 * Mode RECOMMANDER : charge les données observées en base, évalue chaque profil unique
 *   avec les modèles Weka et retourne le top-3 optimisant les classes voulues.
 *
 * Mode SUGGERER : part d'un brouillon saisi, compare avec les publications observées
 *   les plus proches et propose des modifications vérifiées par les modèles.
 *
 * Dans les deux cas, une analyse statistique empirique (taux observés par groupe avec
 * intervalles de Wilson) est toujours fournie en complément.
 */
@Service
public class RecommandationService {

    private static final String[] CIBLES = {"reactions_classe", "commentaires_classe", "vues_classe"};
    private static final int MAX_PROFILS = 3;

    @Value("${app.prediction.db-url:jdbc:postgresql://localhost:5433/facebook}")
    private String dbUrl;

    @Value("${app.prediction.db-user:postgres}")
    private String dbUser;

    @Value("${app.prediction.db-password:}")
    private String dbPassword;

    private final DonneesFacebookBruteRepository bruteRepo;
    private final DonneesFacebookEncodedRepository encodedRepo;

    public RecommandationService(DonneesFacebookBruteRepository bruteRepo,
                                  DonneesFacebookEncodedRepository encodedRepo) {
        this.bruteRepo   = bruteRepo;
        this.encodedRepo = encodedRepo;
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Point d'entrée principal
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Retourne les classes disponibles pour chaque variable cible à partir des
     * derniers modèles entraînés en base (en excluant "non_applicable").
     */
    public Map<String, List<String>> getClassesDisponibles() {
        Map<String, List<String>> result = new LinkedHashMap<>();
        try {
            Map<String, ModelQuality.Lot> lots = chargerModeles();
            for (String cible : CIBLES) {
                List<String> classes = new ArrayList<>();
                ModelQuality.Lot lot = lots.get(cible);
                if (lot != null && lot.entete != null && lot.entete.classAttribute() != null) {
                    var attr = lot.entete.classAttribute();
                    for (int i = 0; i < attr.numValues(); i++) {
                        String val = attr.value(i);
                        if (!"non_applicable".equals(val)) {
                            classes.add(val);
                        }
                    }
                    classes = org.example.vinany.weka.FacebookEncoder.ordonnerClasses(classes);
                }
                result.put(cible, classes);
            }
        } catch (Exception e) {
            for (String cible : CIBLES) {
                result.putIfAbsent(cible, List.of());
            }
        }
        return result;
    }

    /** Ce que contient chaque classe, pour chaque cible, d'après les derniers modèles entraînés. */
    public Map<String, Map<String, String>> getDescriptionsClasses() {
        Map<String, Map<String, String>> result = new LinkedHashMap<>();
        try {
            Map<String, ModelQuality.Lot> lots = chargerModeles();
            for (String cible : CIBLES) {
                ModelQuality.Lot lot = lots.get(cible);
                result.put(cible, lot != null && lot.rapport != null ? lot.rapport.descriptions() : Map.of());
            }
        } catch (Exception e) {
            for (String cible : CIBLES) result.putIfAbsent(cible, Map.of());
        }
        return result;
    }

    public RecommandationResultat recommander(RecommandationRequest req) {
        RecommandationResultat res = new RecommandationResultat();

        if (req == null || req.getCibles() == null || req.getCibles().isEmpty()) {
            res.setErreur("Veuillez spécifier au moins une classe cible (reactions_classe, commentaires_classe, vues_classe).");
            return res;
        }

        try {
            // 1. Charger modèles
            Map<String, ModelQuality.Lot> lots = chargerModeles();
            if (lots.isEmpty()) {
                res.setErreur("Aucun modèle trouvé en base. Veuillez d'abord lancer l'entraînement.");
                return res;
            }

            Map<String, Classifier> models = new LinkedHashMap<>();
            Map<String, Instances> headers = new LinkedHashMap<>();
            for (Map.Entry<String, ModelQuality.Lot> e : lots.entrySet()) {
                if (e.getValue() != null && e.getValue().modele != null && e.getValue().entete != null) {
                    models.put(e.getKey(), e.getValue().modele);
                    headers.put(e.getKey(), e.getValue().entete);
                }
            }

            // 2. Charger données brutes et encodées depuis la base
            List<DonneesFacebookBrute> brutes = bruteRepo.findAll();
            List<DonneesFacebookEncoded> encodes = encodedRepo.findAll();

            // Construire les listes de Maps pour l'analyse statistique
            List<Map<String, String>> brutMaps = toBruteMapList(brutes);
            List<Map<String, String>> encodedMaps = toEncodedMapList(encodes);

            // 3. Analyse support (toujours calculée)
            Map<String, String> cibles = req.getCibles();
            FacebookSupportAnalysis.Resultat support = FacebookSupportAnalysis.analyser(brutMaps, encodedMaps, cibles);
            remplirSupport(res, support, support.tauxGlobal);

            // 4. Mode spécifique
            if (req.getMode() == RecommandationRequest.Mode.SUGGERER) {
                traiterSuggerer(req, res, models, headers, brutMaps, cibles);
            } else {
                traiterRecommander(res, models, headers, brutMaps, cibles);
            }

            if (res.getErreur() == null) {
                res.setMessage("Recommandation calculée avec succès sur " + brutes.size() + " publications observées.");
            }

        } catch (Exception e) {
            res.setErreur("Erreur lors du calcul des recommandations : " + e.getMessage());
        }

        return res;
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Mode RECOMMANDER
    // ─────────────────────────────────────────────────────────────────────────

    private void traiterRecommander(RecommandationResultat res,
                                     Map<String, Classifier> models,
                                     Map<String, Instances> headers,
                                     List<Map<String, String>> brutMaps,
                                     Map<String, String> cibles) throws Exception {
        if (res.isSupportInsuffisant()) {
            res.setMessage("Données observées insuffisantes pour cet objectif. Collectez davantage de données.");
            return;
        }

        List<Map<String, String>> candidats = FacebookInverseOptimizer.deduplicate(brutMaps);
        List<FacebookInverseOptimizer.Candidate> recommandations =
                FacebookInverseOptimizer.recommend(candidats, models, headers, cibles);

        List<RecommandationResultat.ProfilRecommande> profils = new ArrayList<>();
        int limite = Math.min(MAX_PROFILS, recommandations.size());
        for (int i = 0; i < limite; i++) {
            FacebookInverseOptimizer.Candidate c = recommandations.get(i);
            RecommandationResultat.ProfilRecommande p = new RecommandationResultat.ProfilRecommande();
            p.rang = i + 1;
            p.scoreConjoint = Math.round(c.score * 1000.0) / 10.0;
            p.profil = c.raw;
            Map<String, Double> conf = new LinkedHashMap<>();
            c.confidences.forEach((k, v) -> conf.put(k, Math.round(v * 1000.0) / 10.0));
            p.confidences = conf;
            profils.add(p);
        }
        res.setProfilsRecommandes(profils);

        if (profils.isEmpty()) {
            res.setMessage("Aucun profil observé ne satisfait cette combinaison de classes.");
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Mode SUGGERER
    // ─────────────────────────────────────────────────────────────────────────

    private void traiterSuggerer(RecommandationRequest req,
                                  RecommandationResultat res,
                                  Map<String, Classifier> models,
                                  Map<String, Instances> headers,
                                  List<Map<String, String>> brutMaps,
                                  Map<String, String> cibles) throws Exception {
        SimulationRequest brouillonReq = req.getBrouillon();
        if (brouillonReq == null) {
            res.setErreur("Le mode SUGGERER nécessite un brouillon de publication (champ 'brouillon').");
            return;
        }

        Map<String, String> brouillon = brouillonReq.toRawMap();
        List<Map<String, String>> candidats = FacebookInverseOptimizer.deduplicate(brutMaps);

        FacebookSuggestionEngine.Result r = FacebookSuggestionEngine.analyser(
                brouillon, candidats, models, headers, cibles);

        // Score actuel
        Map<String, Double> probasActuelles = new LinkedHashMap<>();
        r.probasActuelles.forEach((k, v) -> probasActuelles.put(k, Math.round(v * 1000.0) / 10.0));
        res.setProbasActuelles(probasActuelles);
        res.setScoreActuel(Math.round(r.scoreActuel * 1000.0) / 10.0);
        res.setScoreReference(Math.round(r.scoreReference * 1000.0) / 10.0);

        // Suggestions
        List<RecommandationResultat.SuggestionItem> items = new ArrayList<>();
        for (FacebookSuggestionEngine.Suggestion s : r.suggestions) {
            RecommandationResultat.SuggestionItem item = new RecommandationResultat.SuggestionItem();
            item.feature = s.feature;
            item.valeurProposee = s.valeur;
            item.texte = s.texte;
            item.scoreApres = Math.round(s.scoreApres * 1000.0) / 10.0;
            item.gain = Math.round(s.gain * 1000.0) / 10.0;
            item.utile = s.gain > FacebookSuggestionEngine.GAIN_MIN;
            items.add(item);
        }
        res.setSuggestions(items);

        // Score amélioré (toutes suggestions utiles appliquées)
        if (r.brouillonAmeliore != null) {
            res.setScoreAmeliore(Math.round(r.scoreAmeliore * 1000.0) / 10.0);
            if (r.probasAmeliorees != null) {
                Map<String, Double> probasAmel = new LinkedHashMap<>();
                r.probasAmeliorees.forEach((k, v) -> probasAmel.put(k, Math.round(v * 1000.0) / 10.0));
                res.setProbasAmeliorees(probasAmel);
            }
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Remplissage du support statistique
    // ─────────────────────────────────────────────────────────────────────────

    private void remplirSupport(RecommandationResultat res, FacebookSupportAnalysis.Resultat support, double tauxGlobal) {
        res.setTotalObservations(support.total);
        res.setCorrespondances(support.correspondances);
        res.setTauxGlobal(Math.round(tauxGlobal * 1000.0) / 10.0);
        res.setSupportInsuffisant(!support.suffisant());

        List<RecommandationResultat.GroupeStat> groupes = new ArrayList<>();
        for (FacebookSupportAnalysis.Groupe g : support.groupes) {
            RecommandationResultat.GroupeStat gs = new RecommandationResultat.GroupeStat();
            gs.dimension = g.dimension;
            gs.valeur = g.valeur;
            gs.n = g.n;
            gs.succes = g.succes;
            gs.taux = Math.round(g.taux * 1000.0) / 10.0;
            gs.bas = Math.round(g.bas * 1000.0) / 10.0;
            gs.haut = Math.round(g.haut * 1000.0) / 10.0;
            gs.suffisant = g.suffisant();
            if (!g.suffisant()) {
                gs.note = "données insuffisantes";
            } else if (tauxGlobal >= g.bas && tauxGlobal <= g.haut) {
                gs.note = "dans la moyenne";
            } else {
                gs.note = g.taux > tauxGlobal ? "au-dessus de la moyenne" : "en dessous de la moyenne";
            }
            groupes.add(gs);
        }
        res.setGroupes(groupes);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Conversion Entités → Maps
    // ─────────────────────────────────────────────────────────────────────────

    private List<Map<String, String>> toBruteMapList(List<DonneesFacebookBrute> brutes) {
        List<Map<String, String>> list = new ArrayList<>();
        for (DonneesFacebookBrute b : brutes) {
            Map<String, String> m = new LinkedHashMap<>();
            m.put("type_post",   nvl(b.getTypePost()));
            m.put("jour_semaine", nvl(b.getJourSemaine()));
            m.put("heure_publication", nvl(b.getHeurePublication()));
            m.put("longueur_message", nvl(b.getLongueurMessage()));
            m.put("nb_hashtags", nvl(b.getNbHashtags()));
            m.put("nb_tags", nvl(b.getNbTags()));
            m.put("contient_lien_externe", b.getContientLienExterne() != null ? (b.getContientLienExterne() ? "true" : "false") : "false");
            m.put("contient_emoji", b.getContientEmoji() != null ? (b.getContientEmoji() ? "true" : "false") : "false");
            m.put("contient_question", b.getContientQuestion() != null ? (b.getContientQuestion() ? "true" : "false") : "false");
            m.put("ratio_image", nvl(b.getRatioImage()));
            m.put("nb_photos_album", nvl(b.getNbPhotosAlbum()));
            m.put("duree_video", nvl(b.getDureeVideo()));
            m.put("longueur_titre_video", nvl(b.getLongueurTitreVideo()));
            m.put("jours_depuis_dernier_post", nvl(b.getJoursDepuisDernierPost()));
            m.put("nb_posts_7j", nvl(b.getNbPosts7j()));
            m.put("nb_posts_30j", nvl(b.getNbPosts30j()));
            list.add(m);
        }
        return list;
    }

    private List<Map<String, String>> toEncodedMapList(List<DonneesFacebookEncoded> encodes) {
        List<Map<String, String>> list = new ArrayList<>();
        for (DonneesFacebookEncoded e : encodes) {
            Map<String, String> m = new LinkedHashMap<>();
            m.put("reactions_classe", nvl(e.getReactionsClasse()));
            m.put("commentaires_classe", nvl(e.getCommentairesClasse()));
            m.put("vues_classe", nvl(e.getVuesClasse()));
            list.add(m);
        }
        return list;
    }

    private static String nvl(Object v) {
        return v == null ? "" : v.toString();
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Chargement des modèles (même pattern que SimulationService)
    // ─────────────────────────────────────────────────────────────────────────

    private Map<String, ModelQuality.Lot> chargerModeles() throws Exception {
        Map<String, ModelQuality.Lot> lots = new LinkedHashMap<>();
        try (Connection conn = DriverManager.getConnection(dbUrl, dbUser, dbPassword)) {
            for (String cible : CIBLES) {
                ModelQuality.Lot lot = chargerDernierModele(conn, cible);
                if (lot != null) lots.put(cible, lot);
            }
        }
        return lots;
    }

    private ModelQuality.Lot chargerDernierModele(Connection conn, String cible) throws Exception {
        String sql = """
                SELECT modele_binaire FROM modeles_classification_facebook
                WHERE variable_cible = ?
                ORDER BY date_entrainement DESC, id DESC
                LIMIT 1
                """;
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, cible);
            try (ResultSet rs = stmt.executeQuery()) {
                if (!rs.next()) return null;
                byte[] bytes = rs.getBytes("modele_binaire");
                if (bytes == null || bytes.length == 0) return null;
                return ModelQuality.deserialiser(bytes);
            }
        }
    }
}
