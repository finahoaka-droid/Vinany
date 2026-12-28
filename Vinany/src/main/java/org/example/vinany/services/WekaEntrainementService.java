package org.example.vinany.services;

import org.example.vinany.dto.EntrainementResultat;
import org.example.vinany.models.DonneesFacebookEncoded;
import org.example.vinany.repositories.DonneesFacebookBruteRepository;
import org.example.vinany.repositories.DonneesFacebookEncodedRepository;
import org.example.vinany.weka.ClassesFacebook;
import org.example.vinany.weka.FacebookEncoder;
import org.example.vinany.weka.ModelQuality;
import org.example.vinany.weka.NiveauPage;
import org.example.vinany.weka.PartageTemporel;
import org.example.vinany.weka.PremieresHeures;
import org.example.vinany.weka.StyleTexte;
import org.example.vinany.weka.TextesProches;
import org.example.vinany.weka.WekaFacebookClassification;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import weka.classifiers.Classifier;
import weka.core.Instances;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;


/**
 * Service Spring qui encapsule la logique de WekaFacebookClassification :
 * évalue, entraîne et stocke les modèles de classification Facebook.
 *
 * <ul>
 *   <li>Lit le CSV encodé {@code output/features_facebook_encoded.csv} (ou le génère depuis la BD)</li>
 *   <li>Choisit le modèle de chaque cible par validation dans le temps (ModelQuality)</li>
 *   <li>L'entraîne sans les derniers mois, gardés pour le test final (PartageTemporel)</li>
 *   <li>Stocke le modèle sérialisé dans la table {@code modeles_classification_facebook}</li>
 * </ul>
 *
 * Endpoint exposé : {@code POST /entrainement/lancer}
 */
@Service
public class WekaEntrainementService {

    private static final String[] CIBLES = {
        "reactions_classe", "commentaires_classe", "vues_classe"
    };

    private final DonneesFacebookEncodedRepository encodedRepo;
    private final DonneesFacebookBruteRepository bruteRepo;
    private final PremieresHeuresService premieresHeures;

    public WekaEntrainementService(DonneesFacebookEncodedRepository encodedRepo,
                                   DonneesFacebookBruteRepository bruteRepo,
                                   PremieresHeuresService premieresHeures) {
        this.encodedRepo = encodedRepo;
        this.bruteRepo = bruteRepo;
        this.premieresHeures = premieresHeures;
    }

    // Credentials PostgreSQL pour le pipeline Weka
    @Value("${app.prediction.db-url:jdbc:postgresql://localhost:5433/facebook}")
    private String dbUrl;

    @Value("${app.prediction.db-user:postgres}")
    private String dbUser;

    @Value("${app.prediction.db-password:}")
    private String dbPassword;

    // Répertoire contenant les CSV générés par la collecte
    @Value("${app.collecte.csv-output-dir:output}")
    private String csvOutputDir;

    private EntrainementResultat dernierResultat;

    public EntrainementResultat getDernierResultat() {
        return dernierResultat;
    }

    // ------------------------------------------------------------------
    // Point d'entrée principal
    // ------------------------------------------------------------------

    /**
     * Lance le pipeline complet : lecture/génération CSV → évaluation → entraînement → stockage en base.
     *
     * @return {@link EntrainementResultat} avec le détail par cible
     */
    public EntrainementResultat lancer() {
        // Désactiver les logs verbeux de Weka pendant le traitement
        Logger.getLogger("").setLevel(Level.SEVERE);

        EntrainementResultat resultat = new EntrainementResultat();
        List<EntrainementResultat.CibleResultat> details = new ArrayList<>();
        List<EntrainementResultat.CibleResultat> suivi = new ArrayList<>();

        String fichier = csvOutputDir + "/features_facebook_encoded.csv";
        File file = new File(fichier);

        // Si la base contient des données encodées, synchroniser/générer le CSV automatiquement
        List<DonneesFacebookEncoded> instancesDb = encodedRepo.findAllChronologique();
        if (!instancesDb.isEmpty()) {
            // Classes faible / moyen / élevé recalculées sur tout l'historique (et enregistrées en base).
            ClassesFacebook.appliquer(instancesDb);
            encodedRepo.saveAll(instancesDb);
            System.out.printf("[WekaEntrainement] Génération automatique du CSV %s depuis %d lignes en base...%n",
                    fichier, instancesDb.size());
            try {
                genererCsvEncoded(instancesDb, bruteRepo.textesParPublication(),
                        premieresHeures.commentairesParPublication(), fichier);
            } catch (Exception e) {
                System.err.println("[WekaEntrainement] Attention, échec de la génération automatique du CSV : " + e.getMessage());
            }
        } else if (!file.exists()) {
            resultat.setErreur("Aucune donnée disponible pour l'entraînement. La base est vide et le fichier "
                    + fichier + " est introuvable. Veuillez d'abord lancer une collecte (/collecte/lancer).");
            resultat.setMessage("Échec du pipeline d'entraînement.");
            resultat.setCibles(details);
            return resultat;
        }

        System.out.printf("[WekaEntrainement] Démarrage pipeline – CSV : %s%n", fichier);

        // 1. Charger le CSV encodé
        Instances data;
        try {
            data = WekaFacebookClassification.charger(fichier);
            System.out.printf("[WekaEntrainement] %d instances chargées.%n", data.numInstances());
        } catch (Exception e) {
            resultat.setErreur("Impossible de lire le CSV encodé (" + fichier + ") : " + e.getMessage());
            resultat.setMessage("Échec du pipeline d'entraînement.");
            resultat.setCibles(details);
            return resultat;
        }

        // 2. Traiter chaque cible et stocker en base
        int nbStockes = 0;
        try (Connection conn = DriverManager.getConnection(dbUrl, dbUser, dbPassword)) {
            for (String cible : CIBLES) {
                System.out.printf("[WekaEntrainement] Traitement cible : %s%n", cible);
                EntrainementResultat.CibleResultat cr = traiterCible(data, cible, PremieresHeures.AVANT_PUBLICATION, conn);
                details.add(cr);
                if (cr.isStocke()) nbStockes++;
                System.out.printf("[WekaEntrainement]   → %s (stocké=%s)%n", cr.getVerdict(), cr.isStocke());
            }
            for (int moment : PremieresHeures.MOMENTS) {
                for (String cible : CIBLES) {
                    System.out.printf("[WekaEntrainement] Traitement suivi à %d h : %s%n", moment, cible);
                    suivi.add(traiterCible(data, cible, moment, conn));
                }
            }
        } catch (SQLException e) {
            resultat.setErreur("Connexion PostgreSQL impossible : " + e.getMessage());
            resultat.setMessage("Échec du pipeline d'entraînement.");
            resultat.setCibles(details);
            return resultat;
        } catch (Exception e) {
            resultat.setErreur("Erreur inattendue pendant le pipeline : " + e.getMessage());
            resultat.setMessage("Échec du pipeline d'entraînement.");
            resultat.setCibles(details);
            return resultat;
        }

        resultat.setMessage(nbStockes + " modèle(s) entraîné(s) et stocké(s) sur "
                + CIBLES.length + " cibles.");
        resultat.setCibles(details);
        resultat.setSuivi(suivi);
        this.dernierResultat = resultat;
        System.out.println("[WekaEntrainement] Pipeline terminé : " + resultat.getMessage());
        return resultat;
    }

    // ------------------------------------------------------------------
    // Traitement d'une seule cible
    // ------------------------------------------------------------------

    private EntrainementResultat.CibleResultat traiterCible(
            Instances data, String cible, int moment, Connection conn) {

        EntrainementResultat.CibleResultat cr = new EntrainementResultat.CibleResultat();
        cr.setCible(cible);
        cr.setMomentHeures(moment);
        boolean suivi = moment != PremieresHeures.AVANT_PUBLICATION;

        try {
            // Préparer le jeu de données pour cette cible
            Instances prepare = ModelQuality.preparer(data, cible, moment);

            // Choisir le modèle par validation dans le temps, puis le mesurer sur les derniers mois
            ModelQuality.Rapport rapport = suivi ? ModelQuality.evaluerSuivi(prepare, cible, moment)
                    : ModelQuality.evaluer(prepare, cible);

            cr.setDescriptionsClasses(rapport.descriptions());
            cr.setVerdict(rapport.verdict);
            cr.setModele(rapport.modele);
            cr.setNbInstances(rapport.n);
            cr.setResume(rapport.resume());
            if (!Double.isNaN(rapport.accuracy))  cr.setAccuracy(rapport.accuracy  * 100);
            if (!Double.isNaN(rapport.baseline))  cr.setBaseline(rapport.baseline  * 100);

            if (rapport.nbTestFinal > 0) {
                cr.setNbTestFinal(rapport.nbTestFinal);
                cr.setAccuracyTestFinal(rapport.accuracyTestFinal * 100);
                cr.setBaselineTestFinal(rapport.baselineTestFinal * 100);
                cr.setMargeTestFinal(rapport.margeTestFinal * 100);
            }

            if (!Double.isNaN(rapport.erreursGraves)) cr.setErreursGraves(rapport.erreursGraves * 100);
            if (!Double.isNaN(rapport.gainPremieresHeures)) {
                cr.setGainPremieresHeures(rapport.gainPremieresHeures * 100);
                cr.setMargeGain(rapport.margeGain * 100);
            }

            // Pas assez de données, ou premières heures sans apport : l'estimation d'avant publication suffit
            if ("aucun".equals(rapport.modele) || suivi && !rapport.apportePremieresHeures()) {
                cr.setStocke(false);
                return cr;
            }

            // Entraîner le meilleur candidat, toujours sans les derniers mois réservés au test final
            ModelQuality.Lot lot = ModelQuality.entrainer(prepare, cible, rapport);

            // Construire le nom d'enregistrement et insérer en base
            String nomDb = "facebook_" + cible + (suivi ? "_" + moment + "h" : "") + "_" + rapport.verdict.toLowerCase();
            stocker(nomDb, cible, lot.modele, lot.entete, rapport, conn);

            cr.setStocke(true);
            cr.setNomModeleDb(nomDb);

        } catch (Exception e) {
            cr.setVerdict("ERREUR");
            cr.setResume("Erreur lors du traitement de " + cible + " : " + e.getMessage());
            cr.setStocke(false);
        }
        return cr;
    }

    // ------------------------------------------------------------------
    // Stockage dans modeles_classification_facebook
    // ------------------------------------------------------------------

    /**
     * Insère le modèle sérialisé (modèle + entête Weka + rapport) dans la table PostgreSQL.
     * La clé de déduplication est laissée à la table (pas d'UPSERT : chaque appel crée
     * un nouvel enregistrement horodaté, conformément au comportement de
     * {@code WekaFacebookClassification}).
     */
    private void stocker(String nom, String cible,
                         Classifier modele, Instances entete,
                         ModelQuality.Rapport rapport, Connection conn) throws Exception {
        String createTableSql = """
                CREATE TABLE IF NOT EXISTS modeles_classification_facebook (
                    id SERIAL PRIMARY KEY,
                    nom_modele VARCHAR(255),
                    variable_cible VARCHAR(100),
                    accuracy DOUBLE PRECISION,
                    date_entrainement TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                    modele_binaire BYTEA,
                    moment_heures INTEGER NOT NULL DEFAULT 0
                );
                """;
        try (Statement stmtCreate = conn.createStatement()) {
            stmtCreate.execute(createTableSql);
        }

        String sql = """
                INSERT INTO modeles_classification_facebook
                    (nom_modele, variable_cible, accuracy, modele_binaire, moment_heures)
                VALUES (?, ?, ?, ?, ?)
                """;
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, nom);
            stmt.setString(2, cible);
            stmt.setDouble(3, Double.isNaN(rapport.accuracy) ? 0 : rapport.accuracy * 100);
            stmt.setBytes(4, ModelQuality.serialiser(modele, entete, rapport));
            stmt.setInt(5, rapport.momentHeures);
            stmt.executeUpdate();
        }
    }

    // ------------------------------------------------------------------
    // Génération automatique du CSV encodé à partir des entités de la BD
    // ------------------------------------------------------------------

    public static void genererCsvEncoded(List<DonneesFacebookEncoded> instances, Map<String, String> textes,
                                         String cheminFichier) throws IOException {
        genererCsvEncoded(instances, textes, Map.of(), cheminFichier);
    }

    /** @param commentaires commentaires reçus à chaque âge connu, par identifiant Facebook */
    public static void genererCsvEncoded(List<DonneesFacebookEncoded> instances, Map<String, String> textes,
                                         Map<String, Map<Integer, Integer>> commentaires,
                                         String cheminFichier) throws IOException {
        if (instances == null || instances.isEmpty()) {
            return;
        }

        // Classes faible / moyen / élevé : mêmes bornes que celles des modèles.
        ClassesFacebook.appliquer(instances);

        File f = new File(cheminFichier);
        File parent = f.getParentFile();
        if (parent != null && !parent.exists()) {
            parent.mkdirs();
        }

        try (PrintWriter writer = new PrintWriter(new OutputStreamWriter(
                new FileOutputStream(f), StandardCharsets.UTF_8))) {

            List<String> colonnes = new ArrayList<>(List.of(
                    "longueur_message", "nb_hashtags", "nb_tags",
                    "contient_lien_externe", "contient_emoji", "contient_question",
                    "type_post_photo", "type_post_album", "type_post_video", "type_post_lien", "type_post_evenement",
                    "ratio_image", "nb_photos_album", "duree_video", "longueur_titre_video",
                    "jour_lundi", "jour_mardi", "jour_mercredi", "jour_jeudi", "jour_vendredi", "jour_samedi",
                    "heure_publication", "jours_depuis_dernier_post", "nb_posts_7j", "nb_posts_30j"));
            colonnes.addAll(List.of("reel", "sans_texte"));
            colonnes.addAll(StyleTexte.COLONNES);
            colonnes.add("sponsorisee");
            colonnes.addAll(NiveauPage.colonnes());
            colonnes.addAll(TextesProches.colonnes());
            colonnes.addAll(PremieresHeures.colonnes());
            colonnes.addAll(List.of("rang_post", ModelQuality.ATTR_RESERVE,
                    "vues", "reactions", "commentaires",
                    "reactions_classe", "commentaires_classe", "vues_classe"));
            writer.println(String.join(",", colonnes));

            NiveauPage niveau = new NiveauPage(instances);
            TextesProches proches = new TextesProches(instances, textes, niveau);
            PremieresHeures premieres = new PremieresHeures(instances, commentaires);
            LocalDateTime debutReserve = PartageTemporel.debutReserve(instances);
            int rang = 0;
            for (DonneesFacebookEncoded e : instances) {
                rang++;
                String rClasse = e.getReactionsClasse();
                String cClasse = e.getCommentairesClasse();
                String vClasse = e.getVuesClasse();

                List<String> line = new ArrayList<>();
                line.add(fmt(e.getLongueurMessage()));
                line.add(fmt(e.getNbHashtags()));
                line.add(fmt(e.getNbTags()));
                line.add(fmt(e.getContientLienExterne()));
                line.add(fmt(e.getContientEmoji()));
                line.add(fmt(e.getContientQuestion()));
                line.add(fmt(e.getTypePostPhoto()));
                line.add(fmt(e.getTypePostAlbum()));
                line.add(fmt(e.getTypePostVideo()));
                line.add(fmt(e.getTypePostLien()));
                line.add(fmt(e.getTypePostEvenement()));
                line.add(fmt(e.getRatioImage()));
                // Non applicable (pas un album / une vidéo) = 0, jamais « manquant » : c'est ce que
                // voit aussi la prédiction, donc le modèle apprend et prédit sur les mêmes valeurs.
                line.add(fmt(orZero(e.getNbPhotosAlbum())));
                line.add(fmt(orZero(e.getDureeVideo())));
                line.add(fmt(orZero(e.getLongueurTitreVideo())));
                line.add(fmt(e.getJourLundi()));
                line.add(fmt(e.getJourMardi()));
                line.add(fmt(e.getJourMercredi()));
                line.add(fmt(e.getJourJeudi()));
                line.add(fmt(e.getJourVendredi()));
                line.add(fmt(e.getJourSamedi()));
                line.add(fmt(e.getHeurePublication()));
                line.add(fmt(FacebookEncoder.encoderJoursDepuisDernierPost(e.getJoursDepuisDernierPost())));
                line.add(fmt(e.getNbPosts7j()));
                line.add(fmt(e.getNbPosts30j()));
                for (Double v : Arrays.asList(e.getReel(), e.getSansTexte(), e.getNbEmojis(),
                        e.getNbSautsLigne(), e.getNbExclamations(), e.getPartMajuscules(), e.getNbChiffres(),
                        e.getSponsorisee())) {
                    line.add(v == null ? "?" : String.valueOf(v)); // pas encore collecté : absent, jamais 0
                }
                niveau.a(e.getDatePublication()).variables(NiveauPage.type(e)).values()
                        .forEach(v -> line.add(v.isNaN() ? "?" : String.valueOf(v)));
                proches.a(e.getDatePublication(), e.getFbPostId() == null ? null : textes.get(e.getFbPostId())).values()
                        .forEach(v -> line.add(v.isNaN() ? "?" : String.valueOf(v)));
                premieres.a(e).values().forEach(v -> line.add(v.isNaN() ? "?" : String.valueOf(v)));
                // Position chronologique (les lignes arrivent triées du plus ancien au plus récent).
                line.add(String.valueOf(rang));
                line.add(PartageTemporel.estReservee(e, debutReserve) ? "1" : "0");
                line.add(fmt(e.getVues()));
                line.add(fmt(e.getReactions()));
                line.add(fmt(e.getCommentaires()));
                line.add(rClasse);
                line.add(cClasse);
                line.add(vClasse);

                writer.println(String.join(",", line));
            }
        }
    }

    private static Double orZero(Double val) { return val == null ? 0.0 : val; }

    private static String fmt(Double val) {
        if (val == null) return "";
        if (val == Math.floor(val) && !Double.isInfinite(val)) {
            return String.valueOf((long) val.doubleValue());
        }
        return String.valueOf(val);
    }
}
