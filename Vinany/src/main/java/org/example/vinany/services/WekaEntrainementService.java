package org.example.vinany.services;

import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.example.vinany.dto.EntrainementProgression;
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
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.logging.Level;
import java.util.logging.Logger;

import static org.example.vinany.services.ModelesPage.CIBLES;

/**
 * Évalue, entraîne et enregistre les modèles d'une page, à partir de ses seules publications.
 * Le calcul se fait hors transaction. Les modèles sont enregistrés ensemble à la fin.
 */
@Slf4j
@Service
public class WekaEntrainementService {

    private static final String FICHIER = "features_facebook_encoded.csv";
    private static final String INTERROMPU = "L'entraînement a été interrompu. Relancez-le.";

    private final DonneesFacebookEncodedRepository encodedRepo;
    private final ModelesClassificationFacebookRepository modeles;
    private final ExecutionService executions;
    private final FichiersPage fichiers;
    private final TransactionTemplate transaction;

    /** Un calcul à la fois : il occupe déjà le processeur. Les autres pages attendent leur tour. */
    private final ExecutorService fil = Executors.newSingleThreadExecutor(tache -> {
        Thread t = new Thread(tache, "entrainement");
        t.setDaemon(true);
        return t;
    });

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

    @PreDestroy
    void arreter() {
        fil.shutdownNow();
    }

    /** État du dernier entraînement de la page, en cours ou fini. */
    public EntrainementProgression progression(UUID page) {
        return executions.derniere(page, Execution.ENTRAINEMENT).map(this::decrire).orElseGet(EntrainementProgression::aucune);
    }

    /** Derniers entraînements finis de la page, le plus récent en premier. */
    public List<EntrainementProgression> historique(UUID page) {
        return executions.finies(page, Execution.ENTRAINEMENT).stream().map(this::decrire).toList();
    }

    /** Rend la main tout de suite. Le calcul se suit avec {@link #progression}. */
    public EntrainementProgression lancerAsync(UUID page) {
        UUID execution = executions.ouvrir(page, Execution.ENTRAINEMENT, Map.of());
        fil.execute(() -> executer(page, execution));
        return progression(page);
    }

    /**
     * Lance le pipeline complet pour une page et attend sa fin.
     *
     * @return {@link EntrainementResultat} avec le détail par cible
     */
    public EntrainementResultat lancer(UUID page) {
        return executer(page, executions.ouvrir(page, Execution.ENTRAINEMENT, Map.of()));
    }

    private EntrainementResultat executer(UUID page, UUID execution) {
        // Désactiver les logs verbeux de Weka pendant le traitement
        Logger.getLogger("weka").setLevel(Level.SEVERE);

        EntrainementResultat resultat;
        try {
            if (executions.demarrer(execution)) {
                executions.avancer(execution, "ENTRAINEMENT_MODELES", 0, CIBLES.size());
                resultat = entrainer(page, execution);
            } else {
                resultat = echec(INTERROMPU);
            }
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
        String empreinte = FicheModele.sha256(Files.readAllBytes(Path.of(fichier)));
        CSVLoader loader = new CSVLoader();
        loader.setNominalAttributes(indicesColonnesClasse(fichier));
        loader.setSource(new File(fichier));
        Instances data = loader.getDataSet();
        log.info("Entraînement {} : page {}, {} publications", execution, page, data.numInstances());

        List<EntrainementResultat.CibleResultat> details = new ArrayList<>();
        List<ModelesClassificationFacebook> nouveaux = new ArrayList<>();
        for (String cible : CIBLES) {
            details.add(traiterCible(data, cible, nouveaux));
            executions.avancer(execution, "ENTRAINEMENT_MODELES", details.size(), CIBLES.size());
        }
        transaction.executeWithoutResult(t -> {
            Execution e = executions.exigerActive(execution);
            e.setVersionEncodeur(FacebookEncoder.VERSION);
            e.setEmpreinteDonnees(empreinte);
            nouveaux.forEach(m -> {
                m.setRattachementId(page);
                m.setExecutionId(execution);
            });
            modeles.saveAll(nouveaux);
        });
        nouveaux.forEach(m -> details.stream().filter(d -> d.getCible().equals(m.getVariableCible()))
                .forEach(d -> d.setModeleId(m.getId())));

        EntrainementResultat resultat = new EntrainementResultat();
        resultat.setMessage(nouveaux.size() + " modèle(s) entraîné(s) et stocké(s) sur " + CIBLES.size() + " cibles.");
        resultat.setCibles(details);
        resultat.setNbPublications(lignes.size());
        List<LocalDate> jours = lignes.stream().map(DonneesFacebookEncoded::getDatePublication)
                .filter(Objects::nonNull).map(LocalDateTime::toLocalDate).toList();
        if (!jours.isEmpty()) {
            resultat.setPremierePublication(jours.get(0).toString());
            resultat.setDernierePublication(jours.get(jours.size() - 1).toString());
        }
        log.info("Entraînement {} : {}", execution, resultat.getMessage());
        return resultat;
    }

    private EntrainementProgression decrire(Execution e) {
        int total = e.getProgressionTotale() == null ? CIBLES.size() : e.getProgressionTotale();
        int actuel = e.getProgressionActuelle() == null ? 0 : e.getProgressionActuelle();
        EntrainementResultat resultat = executions.lire(e, EntrainementResultat.class);
        String erreur = !Execution.ERREUR.equals(e.getEtatCode()) ? null
                : resultat == null || resultat.getErreur() == null ? INTERROMPU : resultat.getErreur();
        String message;
        if (Execution.EN_ATTENTE.equals(e.getEtatCode())) {
            message = "En attente de démarrage.";
        } else if (e.estActive()) {
            message = actuel < CIBLES.size() ? "Évaluation des " + ModelesPage.libelle(CIBLES.get(actuel)) + "."
                    : "Enregistrement des modèles.";
        } else {
            message = erreur != null ? erreur : resultat == null ? null : resultat.getMessage();
        }
        return new EntrainementProgression(e.getId(), e.getEtatCode(), e.estActive(), actuel, total, message,
                e.getDateCreation(), e.getDateFin(), erreur == null ? resultat : null, erreur);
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
        // Relire ce qui vient d'être écrit vérifie aussi que le modèle servira à prédire.
        FicheModele.remplir(m, ModelQuality.deserialiser(m.getModeleBinaire()));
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
