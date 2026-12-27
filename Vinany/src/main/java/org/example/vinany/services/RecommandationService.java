package org.example.vinany.services;

import lombok.extern.slf4j.Slf4j;
import org.example.vinany.dto.ObjectifCible;
import org.example.vinany.dto.RecommandationRequest;
import org.example.vinany.dto.RecommandationResultat;
import org.example.vinany.dto.SimulationRequest;
import org.example.vinany.dto.VersionModele;
import org.example.vinany.models.DonneesFacebookBrute;
import org.example.vinany.models.DonneesFacebookEncoded;
import org.example.vinany.repositories.DonneesFacebookBruteRepository;
import org.example.vinany.repositories.DonneesFacebookEncodedRepository;
import org.example.vinany.services.ModelesPage.ModeleChoisi;
import org.example.vinany.weka.ClassesFacebook;
import org.example.vinany.weka.FacebookEncoder;
import org.example.vinany.weka.FacebookInverseOptimizer;
import org.example.vinany.weka.FacebookSuggestionEngine;
import org.example.vinany.weka.FacebookSupportAnalysis;
import org.example.vinany.weka.ModelQuality;
import org.springframework.stereotype.Service;
import weka.classifiers.Classifier;
import weka.core.Instances;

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
@Slf4j
@Service
public class RecommandationService {

    private static final int MAX_PROFILS = 3;

    private final DonneesFacebookBruteRepository bruteRepo;
    private final DonneesFacebookEncodedRepository encodedRepo;
    private final ModelesPage modeles;

    public RecommandationService(DonneesFacebookBruteRepository bruteRepo,
                                  DonneesFacebookEncodedRepository encodedRepo,
                                  ModelesPage modeles) {
        this.bruteRepo   = bruteRepo;
        this.encodedRepo = encodedRepo;
        this.modeles = modeles;
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Point d'entrée principal
    // ─────────────────────────────────────────────────────────────────────────

    /** Classes proposées par le dernier modèle de chaque cible, avec leur tranche et la version à garder pour le calcul. */
    public Map<String, ObjectifCible> getObjectifs(UUID page) {
        Map<String, ModeleChoisi> choisis = modeles.choisir(page, ModelesPage.CIBLES, Map.of());
        Map<String, ObjectifCible> objectifs = new LinkedHashMap<>();
        for (String cible : ModelesPage.CIBLES) {
            ModeleChoisi choisi = choisis.get(cible);
            ModelQuality.Lot lot = choisi == null ? null : choisi.lot();
            objectifs.put(cible, new ObjectifCible(choisi == null ? null : choisi.version(), classes(lot),
                    lot == null || lot.rapport == null ? Map.of() : lot.rapport.descriptions()));
        }
        return objectifs;
    }

    private static List<String> classes(ModelQuality.Lot lot) {
        if (lot == null) return List.of();
        List<String> classes = new ArrayList<>();
        var attribut = lot.entete.classAttribute();
        for (int i = 0; i < attribut.numValues(); i++) {
            if (!ClassesFacebook.NON_APPLICABLE.equals(attribut.value(i))) classes.add(attribut.value(i));
        }
        return FacebookEncoder.ordonnerClasses(classes);
    }

    /** Classes disponibles pour chaque cible, d'après les derniers modèles entraînés. */
    public Map<String, List<String>> getClassesDisponibles(UUID page) {
        Map<String, List<String>> classes = new LinkedHashMap<>();
        getObjectifs(page).forEach((cible, o) -> classes.put(cible, o.classes()));
        return classes;
    }

    /** Ce que contient chaque classe, pour chaque cible, d'après les derniers modèles entraînés. */
    public Map<String, Map<String, String>> getDescriptionsClasses(UUID page) {
        Map<String, Map<String, String>> descriptions = new LinkedHashMap<>();
        getObjectifs(page).forEach((cible, o) -> descriptions.put(cible, o.descriptions()));
        return descriptions;
    }

    public RecommandationResultat recommander(UUID page, RecommandationRequest req) {
        RecommandationResultat res = new RecommandationResultat();

        if (req == null || req.getCibles() == null || req.getCibles().isEmpty()) {
            res.setErreur("Veuillez spécifier au moins une classe cible (reactions_classe, commentaires_classe, vues_classe).");
            return res;
        }

        Map<String, String> cibles = req.getCibles();
        for (String cible : cibles.keySet()) {
            if (!ModelesPage.CIBLES.contains(cible)) {
                res.setErreur("Une des cibles demandées n'existe pas (reactions_classe, commentaires_classe ou vues_classe).");
                return res;
            }
        }
        // Un modèle disparu ou étranger à la page est refusé avant tout calcul (404 ou 422).
        Map<String, ModeleChoisi> choisis = modeles.choisir(page, cibles.keySet(), req.getModelesParCible());
        for (String cible : cibles.keySet()) {
            if (!choisis.containsKey(cible)) {
                res.setErreur("Aucun modèle trouvé pour les " + ModelesPage.libelle(cible)
                        + ". Lancez l'entraînement ou retirez cet objectif.");
                return res;
            }
            ModelQuality.Lot lot = choisis.get(cible).lot();
            if (lot == null) throw ModelesPage.dernierInutilisable(cible);
            if (lot.rapport == null || lot.rapport.tranches == null) {
                res.setErreur("Le modèle des " + ModelesPage.libelle(cible)
                        + " n'indique pas ses tranches. Relancez l'entraînement pour obtenir des conseils.");
                return res;
            }
        }

        try {
            Map<String, Classifier> models = new LinkedHashMap<>();
            Map<String, Instances> headers = new LinkedHashMap<>();
            Map<String, Map<String, String>> tranches = new LinkedHashMap<>();
            Map<String, VersionModele> versions = new LinkedHashMap<>();
            choisis.forEach((cible, choisi) -> {
                models.put(cible, choisi.lot().modele);
                headers.put(cible, choisi.lot().entete);
                tranches.put(cible, choisi.lot().rapport.tranches);
                versions.put(cible, choisi.version());
            });
            res.setModeles(versions);

            // 2. Charger données brutes et encodées depuis la base
            List<DonneesFacebookBrute> brutes = bruteRepo.findByRattachementIdOrderById(page);
            List<Map<String, String>> brutMaps = toBruteMapList(brutes);

            // L'analyse statistique lit les deux listes par position : une publication, une place.
            Map<String, DonneesFacebookEncoded> parPost = new HashMap<>();
            encodedRepo.chronologie(page).forEach(e -> parPost.put(e.getFbPostId(), e));
            List<DonneesFacebookBrute> appariees = brutes.stream()
                    .filter(b -> b.getFbPostId() != null && parPost.containsKey(b.getFbPostId())).toList();
            List<Map<String, String>> encodedMaps = appariees.stream()
                    .map(b -> classer(parPost.get(b.getFbPostId()), tranches)).toList();

            // 3. Analyse support (toujours calculée)
            FacebookSupportAnalysis.Resultat support = FacebookSupportAnalysis.analyser(toBruteMapList(appariees), encodedMaps, cibles);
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
            log.error("Conseils interrompus : page {}", page, e);
            res.setErreur("Le calcul des conseils a échoué. Relancez l'entraînement si le problème persiste.");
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

    /**
     * Classe les mesures d'une publication avec les tranches des modèles retenus. Les classes enregistrées
     * suivent les seuils du jour, qui peuvent avoir changé depuis l'entraînement.
     */
    private static Map<String, String> classer(DonneesFacebookEncoded e, Map<String, Map<String, String>> tranches) {
        Map<String, String> classes = new LinkedHashMap<>();
        tranches.forEach((cible, t) -> {
            Double mesure = switch (cible) {
                case "reactions_classe" -> e.getReactions();
                case "commentaires_classe" -> e.getCommentaires();
                default -> e.getVues();
            };
            String classe = mesure == null ? null : FacebookEncoder.classerSelonTranches(mesure, t);
            classes.put(cible, classe == null ? ClassesFacebook.NON_APPLICABLE : classe);
        });
        return classes;
    }

    private static String nvl(Object v) {
        return v == null ? "" : v.toString();
    }
}
