package org.example.vinany.services;

import lombok.extern.slf4j.Slf4j;
import org.example.vinany.dto.EntrainementResultat;
import org.example.vinany.models.DonneesFacebookEncoded;
import org.example.vinany.models.Execution;
import org.example.vinany.models.ModelesClassificationFacebook;
import org.example.vinany.repositories.DonneesFacebookEncodedRepository;
import org.example.vinany.repositories.ModelesClassificationFacebookRepository;
import org.example.vinany.weka.ClassesFacebook;
import org.example.vinany.weka.FacebookEncoder;
import org.example.vinany.weka.ModelQuality;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import weka.classifiers.Classifier;
import weka.core.Instances;
import weka.core.UnsupportedAttributeTypeException;
import weka.core.converters.CSVLoader;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Évalue, entraîne et enregistre les modèles d'une page, à partir de ses seules publications.
 * Le calcul se fait hors transaction. Les modèles sont enregistrés ensemble à la fin.
 */
@Slf4j
@Service
public class WekaEntrainementService {

    private static final String[] CIBLES = {
        "reactions_classe", "commentaires_classe", "vues_classe"
    };
    private static final String FICHIER = "features_facebook_encoded.csv";

    private final DonneesFacebookEncodedRepository encodedRepo;
    private final ModelesClassificationFacebookRepository modeles;
    private final ExecutionService executions;
    private final FichiersPage fichiers;
    private final TransactionTemplate transaction;

    public WekaEntrainementService(DonneesFacebookEncodedRepository encodedRepo,
                                   ModelesClassificationFacebookRepository modeles,
                                   ExecutionService executions,
                                   FichiersPage fichiers,
                                   PlatformTransactionManager transactions) {
        this.encodedRepo = encodedRepo;
        this.modeles = modeles;
        this.executions = executions;
        this.fichiers = fichiers;
        this.transaction = new TransactionTemplate(transactions);
    }

    /** Dernier entraînement réussi de la page, ou null. */
    public EntrainementResultat getDernierResultat(UUID page) {
        return executions.dernierResultat(page, Execution.ENTRAINEMENT, EntrainementResultat.class).orElse(null);
    }

    /**
     * Lance le pipeline complet pour une page.
     *
     * @return {@link EntrainementResultat} avec le détail par cible
     */
    public EntrainementResultat lancer(UUID page) {
        // Désactiver les logs verbeux de Weka pendant le traitement
        Logger.getLogger("weka").setLevel(Level.SEVERE);

        UUID execution = executions.ouvrir(page, Execution.ENTRAINEMENT, Map.of());
        EntrainementResultat resultat;
        try {
            executions.demarrer(execution);
            executions.avancer(execution, "ENTRAINEMENT_MODELES", 0, CIBLES.length);
            resultat = entrainer(page, execution);
        } catch (Exception e) {
            log.error("Entraînement {} interrompu", execution, e);
            resultat = echec("L'entraînement a échoué. Les modèles précédents sont conservés.");
        }
        boolean partiel = resultat.getCibles().stream().anyMatch(c -> !c.isStocke());
        executions.clore(execution, resultat.getErreur() != null ? Execution.ERREUR
                : partiel ? Execution.PARTIEL : Execution.TERMINE, resultat);
        return resultat;
    }

    private EntrainementResultat entrainer(UUID page, UUID execution) throws Exception {
        // Classes recalculées sur tout l'historique de la page, et enregistrées en base.
        List<DonneesFacebookEncoded> lignes = transaction.execute(t -> {
            List<DonneesFacebookEncoded> l = encodedRepo.chronologie(page);
            ClassesFacebook.appliquer(l);
            return l;
        });
        if (lignes.isEmpty()) {
            return echec("Aucune publication disponible pour cette page. Lancez d'abord une collecte.");
        }

        String fichier = fichiers.dossier(page).resolve(FICHIER).toString();
        genererCsvEncoded(lignes, fichier);
        CSVLoader loader = new CSVLoader();
        loader.setNominalAttributes(indicesColonnesClasse(fichier));
        loader.setSource(new File(fichier));
        Instances data = loader.getDataSet();
        log.info("Entraînement {} : page {}, {} publications", execution, page, data.numInstances());

        List<EntrainementResultat.CibleResultat> details = new ArrayList<>();
        List<ModelesClassificationFacebook> nouveaux = new ArrayList<>();
        for (String cible : CIBLES) {
            details.add(traiterCible(data, cible, nouveaux));
            executions.avancer(execution, "ENTRAINEMENT_MODELES", details.size(), CIBLES.length);
        }
        transaction.executeWithoutResult(t -> {
            executions.exigerActive(execution);
            nouveaux.forEach(m -> {
                m.setRattachementId(page);
                m.setExecutionId(execution);
            });
            modeles.saveAll(nouveaux);
        });

        EntrainementResultat resultat = new EntrainementResultat();
        resultat.setMessage(nouveaux.size() + " modèle(s) entraîné(s) et stocké(s) sur " + CIBLES.length + " cibles.");
        resultat.setCibles(details);
        log.info("Entraînement {} : {}", execution, resultat.getMessage());
        return resultat;
    }

    private static EntrainementResultat echec(String erreur) {
        EntrainementResultat resultat = new EntrainementResultat();
        resultat.setErreur(erreur);
        resultat.setMessage("Échec du pipeline d'entraînement.");
        resultat.setCibles(new ArrayList<>());
        return resultat;
    }

    // ------------------------------------------------------------------
    // Traitement d'une seule cible
    // ------------------------------------------------------------------

    private EntrainementResultat.CibleResultat traiterCible(
            Instances data, String cible, List<ModelesClassificationFacebook> nouveaux) {

        EntrainementResultat.CibleResultat cr = new EntrainementResultat.CibleResultat();
        cr.setCible(cible);

        try {
            // Préparer le jeu de données pour cette cible
            Instances prepare = ModelQuality.preparer(data, cible);

            // Évaluer par validation croisée répétée
            ModelQuality.Rapport rapport = ModelQuality.evaluer(prepare, cible);

            cr.setDescriptionsClasses(rapport.descriptions());
            cr.setVerdict(rapport.verdict);
            cr.setModele(rapport.modele);
            cr.setNbInstances(rapport.n);
            cr.setResume(rapport.resume());
            if (!Double.isNaN(rapport.accuracy))  cr.setAccuracy(rapport.accuracy  * 100);
            if (!Double.isNaN(rapport.baseline))  cr.setBaseline(rapport.baseline  * 100);

            // Si pas assez de données, on ne peut pas entraîner
            if ("aucun".equals(rapport.modele)) {
                cr.setStocke(false);
                return cr;
            }

            // Entraîner le meilleur candidat sur toutes les données
            Classifier modele = ModelQuality.entrainer(prepare, cible, rapport.modele);
            Instances entete  = ModelQuality.retirerNum(prepare, cible);

            // Construire le nom d'enregistrement 
            String nomDb = "facebook_" + cible + "_" + rapport.verdict.toLowerCase();
            nouveaux.add(modele(nomDb, cible, modele, entete, rapport));

            cr.setStocke(true);
            cr.setNomModeleDb(nomDb);

        } catch (UnsupportedAttributeTypeException uneSeuleClasse) {
            cr.setVerdict(ModelQuality.INSUFFISANT);
            cr.setResume("Toutes les publications sont dans la même tranche : il n'y a rien à distinguer pour cette cible.");
            cr.setStocke(false);
        } catch (Exception e) {
            cr.setVerdict("ERREUR");
            log.error("Cible {} non entraînée", cible, e);
            cr.setResume("Erreur lors du traitement de " + cible + ".");
            cr.setStocke(false);
        }
        return cr;
    }

    /** Chaque entraînement ajoute un modèle daté : les précédents restent consultables. */
    private static ModelesClassificationFacebook modele(String nom, String cible, Classifier modele, Instances entete,
                                                       ModelQuality.Rapport rapport) throws Exception {
        ModelesClassificationFacebook m = new ModelesClassificationFacebook();
        m.setNomModele(nom);
        m.setVariableCible(cible);
        m.setAccuracy(Double.isNaN(rapport.accuracy) ? 0 : rapport.accuracy * 100);
        m.setDateEntrainement(LocalDateTime.now());
        m.setModeleBinaire(ModelQuality.serialiser(modele, entete, rapport));
        return m;
    }

    // ------------------------------------------------------------------
    // Utilitaire : indices (1-based) des colonnes _classe dans le CSV
    // ------------------------------------------------------------------

    private static String indicesColonnesClasse(String fichier) throws Exception {
        try (BufferedReader reader = new BufferedReader(
                new FileReader(fichier, StandardCharsets.UTF_8))) {
            String[] colonnes = reader.readLine().split(",");
            StringBuilder indices = new StringBuilder();
            for (int i = 0; i < colonnes.length; i++) {
                if (colonnes[i].trim().endsWith("_classe")) {
                    if (!indices.isEmpty()) indices.append(",");
                    indices.append(i + 1);
                }
            }
            return indices.toString();
        }
    }

    // ------------------------------------------------------------------
    // Génération automatique du CSV encodé à partir des entités de la BD
    // ------------------------------------------------------------------

    public static void genererCsvEncoded(List<DonneesFacebookEncoded> instances, String cheminFichier) throws IOException {
        if (instances == null || instances.isEmpty()) {
            return;
        }

        // Classes faible / moyen / élevé : mêmes seuils que ceux des modèles (tout l'historique).
        ClassesFacebook.appliquer(instances);

        File f = new File(cheminFichier);
        File parent = f.getParentFile();
        if (parent != null && !parent.exists()) {
            parent.mkdirs();
        }

        try (PrintWriter writer = new PrintWriter(new OutputStreamWriter(
                new FileOutputStream(f), StandardCharsets.UTF_8))) {

            writer.println(String.join(",",
                    "longueur_message", "nb_hashtags", "nb_tags",
                    "contient_lien_externe", "contient_emoji", "contient_question",
                    "type_post_photo", "type_post_album", "type_post_video", "type_post_lien", "type_post_evenement",
                    "ratio_image", "nb_photos_album", "duree_video", "longueur_titre_video",
                    "jour_lundi", "jour_mardi", "jour_mercredi", "jour_jeudi", "jour_vendredi", "jour_samedi",
                    "heure_publication", "jours_depuis_dernier_post", "nb_posts_7j", "nb_posts_30j",
                    "rang_post",
                    "vues", "reactions", "commentaires",
                    "reactions_classe", "commentaires_classe", "vues_classe"
            ));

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
                // Position chronologique (les lignes arrivent triées du plus ancien au plus récent).
                line.add(String.valueOf(rang));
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
