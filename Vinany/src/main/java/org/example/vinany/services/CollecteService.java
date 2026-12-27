package org.example.vinany.services;

import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.example.vinany.dto.CollecteProgression;
import org.example.vinany.dto.CollecteRequest;
import org.example.vinany.dto.CollecteResultat;
import org.example.vinany.dto.PageActive;
import org.example.vinany.exception.CompteException;
import org.example.vinany.exception.JetonRefuseException;
import org.example.vinany.models.DonneesFacebookBrute;
import org.example.vinany.models.DonneesFacebookEncoded;
import org.example.vinany.models.Execution;
import org.example.vinany.repositories.DonneesFacebookBruteRepository;
import org.example.vinany.repositories.DonneesFacebookEncodedRepository;
import org.example.vinany.weka.ClassesFacebook;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.FileWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Stream;

/**
 * Collecte des publications d'une page. Les appels à Meta se font hors transaction : une erreur avant
 * l'enregistrement laisse l'historique intact. Le jeton reste en mémoire le temps de la tâche.
 */
@Slf4j
@Service
public class CollecteService {

    private static final DateTimeFormatter FILE_TS = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");
    /** Au-delà, une collecte attend qu'une autre se termine. */
    private static final int COLLECTES_SIMULTANEES = 2;
    /** Couvre la fenêtre de 30 jours, plus le décalage horaire. */
    private static final int JOURS_PRECEDENTS = 32;

    private final FacebookGraphApiService            graphApi;
    private final FacebookEncoderService             encoder;
    private final DonneesFacebookBruteRepository     bruteRepo;
    private final DonneesFacebookEncodedRepository   encodedRepo;
    private final ExecutionService                   executions;
    private final FichiersPage                       fichiers;
    private final TransactionTemplate                transaction;

    /** Posts plus récents que ça : ignorés (réactions et vues pas encore stabilisées). */
    private final int ageMinJours;

    private final ExecutorService fils = Executors.newFixedThreadPool(COLLECTES_SIMULTANEES, tache -> {
        Thread fil = new Thread(tache, "collecte");
        fil.setDaemon(true);
        return fil;
    });

    public CollecteService(FacebookGraphApiService graphApi,
                           FacebookEncoderService encoder,
                           DonneesFacebookBruteRepository bruteRepo,
                           DonneesFacebookEncodedRepository encodedRepo,
                           ExecutionService executions,
                           FichiersPage fichiers,
                           PlatformTransactionManager transactions,
                           @Value("${app.collecte.age-min-jours:7}") int ageMinJours) {
        this.graphApi    = graphApi;
        this.encoder     = encoder;
        this.bruteRepo   = bruteRepo;
        this.encodedRepo = encodedRepo;
        this.executions  = executions;
        this.fichiers    = fichiers;
        this.transaction = new TransactionTemplate(transactions);
        this.ageMinJours = ageMinJours;
    }

    @PreDestroy
    void arreter() {
        fils.shutdownNow();
    }

    /**
     * La page et son jeton sont fixés au lancement. Un changement de page ailleurs n'a pas d'effet ici.
     *
     * @return identifiant de la tâche
     */
    public UUID lancerAsync(CollecteRequest req, PageActive page, AccesPage acces) {
        UUID execution = ouvrir(req, page);
        fils.execute(() -> executer(execution, req, page, acces));
        return execution;
    }

    public CollecteResultat lancer(CollecteRequest req, PageActive page, AccesPage acces) {
        return executer(ouvrir(req, page), req, page, acces);
    }

    /** État de la dernière collecte de la page. */
    public CollecteProgression progression(UUID page) {
        return executions.derniere(page, Execution.COLLECTE).map(this::decrire).orElseGet(CollecteProgression::new);
    }

    /** Refuse une période illisible avant de vérifier le jeton ou de créer une page. */
    public static void verifierPeriode(String since, String until) {
        try {
            if (LocalDate.parse(since).isAfter(LocalDate.parse(until))) {
                throw periodeInvalide("La date de début doit précéder la date de fin.");
            }
        } catch (DateTimeException e) {
            throw periodeInvalide("Cette période contient une date qui n'existe pas.");
        }
    }

    private static CompteException periodeInvalide(String message) {
        return new CompteException(HttpStatus.UNPROCESSABLE_ENTITY, "PERIODE_INVALIDE", message);
    }

    private UUID ouvrir(CollecteRequest req, PageActive page) {
        verifierPeriode(req.getSince(), req.getUntil());
        return executions.ouvrir(page.id(), Execution.COLLECTE,
                Map.of("since", req.getSince(), "until", req.getUntil()));
    }

    private CollecteResultat executer(UUID execution, CollecteRequest req, PageActive page, AccesPage acces) {
        try {
            if (!executions.demarrer(execution)) {
                CollecteResultat res = echec(req, "La collecte a été interrompue. Relancez-la.");
                executions.clore(execution, Execution.ERREUR, res);
                return res;
            }
            log.info("Collecte {} : page {}, {} à {}", execution, page.id(), req.getSince(), req.getUntil());
            CollecteResultat res = collecter(execution, req, page, acces);
            boolean reussie = res.getNbLignesBrutes() > 0;
            executions.clore(execution, reussie ? Execution.TERMINE : Execution.ERREUR, res);
            log.info("Collecte {} : {} publications enregistrées", execution, res.getNbLignesBrutes());
            return res;
        } catch (JetonRefuseException e) {
            CollecteResultat res = echecApi(req, e.getMessage());
            executions.clore(execution, Execution.ERREUR, res);
            return res;
        } catch (RuntimeException e) {
            log.error("Collecte {} interrompue", execution, e);
            CollecteResultat res = echec(req, "La collecte a échoué. Aucune publication n'a été enregistrée.");
            executions.clore(execution, Execution.ERREUR, res);
            return res;
        }
    }

    private CollecteResultat collecter(UUID execution, CollecteRequest req, PageActive page, AccesPage acces) {
        executions.avancer(execution, "RECUPERATION_POSTS", 0, 0);
        FacebookGraphApiService.PostsResult lus = graphApi.getPosts(acces, req.getSince(), req.getUntil());
        if (!lus.isOk()) return echecApi(req, lus.erreur);
        List<Map<String, Object>> posts = lus.posts;
        if (posts.isEmpty()) {
            return echec(req, "Aucune publication trouvée sur la période donnée. Vérifiez le token ou la plage de dates.");
        }

        // Sans les semaines qui précèdent, les compteurs à 7 et 30 jours seraient faux sur une période courte.
        LocalDate debut = LocalDate.parse(req.getSince());
        FacebookGraphApiService.PostsResult avant = graphApi.getDates(acces,
                debut.minusDays(JOURS_PRECEDENTS).toString(), debut.plusDays(1).toString());
        if (!avant.isOk()) return echecApi(req, avant.erreur);
        LocalDateTime premiere = Stream.concat(posts.stream(), avant.posts.stream())
                .map(FacebookEncoderService::dateUtc).min(Comparator.naturalOrder()).orElseThrow();

        executions.avancer(execution, "TRAITEMENT_POSTS", 0, posts.size());
        List<String> avertissements = new ArrayList<>();
        List<DonneesFacebookBrute> brutes = encoder.buildBruteEntities(acces, posts, avant.posts,
                bruteRepo.dernierePublicationAvant(page.id(), premiere),
                (actuel, total) -> executions.avancer(execution, "TRAITEMENT_POSTS", actuel, total),
                avertissements, ageMinJours);
        avertissements.forEach(a -> log.warn("Collecte {} : {}", execution, a));

        CollecteResultat res = echec(req, "Aucune publication exploitable : toutes ont été ignorées (voir les avertissements).");
        res.setNbPublicationsCollectees(posts.size());
        res.setNbPublicationsIgnorees(avertissements.size());
        res.setAvertissements(avertissements);
        if (brutes.isEmpty()) return res;

        executions.avancer(execution, "ENCODAGE", posts.size(), posts.size());
        List<DonneesFacebookEncoded> encoded = encoder.buildEncodedEntities(brutes);

        executions.avancer(execution, "SAUVEGARDE", posts.size(), posts.size());
        Enregistrement e = transaction.execute(t -> enregistrer(execution, page.id(), brutes, encoded));

        executions.avancer(execution, "GENERATION_CSV", posts.size(), posts.size());
        ecrireFichiers(page, req, e, res);

        res.setNbLignesBrutes(e.brutes().size());
        res.setNbLignesEncoded(e.encoded().size());
        res.setNbLignesMisesAJour(e.misesAJour());
        res.setNbLignesCreees(e.brutes().size() - e.misesAJour());
        res.setMessage("Collecte terminée avec succès.");
        return res;
    }

    private record Enregistrement(List<DonneesFacebookBrute> brutes, List<DonneesFacebookEncoded> encoded, int misesAJour) {}

    private Enregistrement enregistrer(UUID execution, UUID page, List<DonneesFacebookBrute> brutes,
                                       List<DonneesFacebookEncoded> encoded) {
        executions.exigerActive(execution);
        // Un post déjà collecté pour cette page (même fb_post_id) est mis à jour, pas dupliqué.
        int misesAJour = rattacherAuxLignesExistantes(page, brutes, encoded);
        brutes.forEach(b -> {
            b.setRattachementId(page);
            b.setDerniereCollecteId(execution);
        });
        encoded.forEach(e -> e.setRattachementId(page));
        List<DonneesFacebookBrute> savedBrutes = bruteRepo.saveAll(brutes);
        bruteRepo.flush();
        List<DonneesFacebookEncoded> savedEncoded = encodedRepo.saveAllAndFlush(encoded);
        // Les seuils des classes dépendent de tout l'historique de la page.
        ClassesFacebook.appliquer(encodedRepo.chronologie(page));
        return new Enregistrement(savedBrutes, savedEncoded, misesAJour);
    }

    /** Les données sont déjà enregistrées : un fichier manquant ne fait pas échouer la collecte. */
    private void ecrireFichiers(PageActive page, CollecteRequest req, Enregistrement e, CollecteResultat res) {
        try {
            Path dossier = fichiers.dossier(page.id());
            res.setCheminCsvTrace(writeCsvTrace(dossier, page, e.brutes(), e.encoded(), req.getSince(), req.getUntil()));
            res.setCheminCsvTraceEncoded(writeEncodedCsvTrace(dossier, page, e.encoded(), req.getSince(), req.getUntil()));
        } catch (IOException ex) {
            log.error("Fichiers de trace non écrits : page {}", page.id(), ex);
        }
    }

    private static CollecteResultat echec(CollecteRequest req, String message) {
        CollecteResultat res = new CollecteResultat();
        res.setSince(req.getSince());
        res.setUntil(req.getUntil());
        res.setMessage(message);
        return res;
    }

    private static CollecteResultat echecApi(CollecteRequest req, String erreur) {
        CollecteResultat res = echec(req, "Erreur lors de l'appel à l'API Facebook : " + erreur);
        res.setErreurApi(erreur);
        return res;
    }

    private CollecteProgression decrire(Execution e) {
        CollecteProgression p = new CollecteProgression();
        p.setExecutionId(e.getId());
        p.setEnCours(e.estActive());
        int total = e.getProgressionTotale() == null ? 0 : e.getProgressionTotale();
        int actuel = e.getProgressionActuelle() == null ? 0 : e.getProgressionActuelle();
        p.setTotal(total);
        p.setActuel(actuel);
        p.setPourcentage(total == 0 ? 0 : Math.round(actuel * 1000.0 / total) / 10.0);
        if (e.getParametres() != null) {
            p.setSince((String) e.getParametres().get("since"));
            p.setUntil((String) e.getParametres().get("until"));
        }
        p.setDebutTimestamp(millis(e.getDateDebut()));
        p.setFinTimestamp(millis(e.getDateFin()));

        if (e.estActive()) {
            String etape = e.getEtapeCode() == null ? "RECUPERATION_POSTS" : e.getEtapeCode();
            p.setEtape(etape);
            p.setMessage(Execution.EN_ATTENTE.equals(e.getEtatCode()) ? "En attente de la fin d'une autre collecte..."
                    : switch (etape) {
                        case "TRAITEMENT_POSTS" -> actuel + "/" + total + " publications";
                        case "ENCODAGE" -> "Encodage des variables numériques et catégorielles...";
                        case "SAUVEGARDE" -> "Enregistrement des publications...";
                        case "GENERATION_CSV" -> "Génération des fichiers CSV de trace...";
                        default -> "Récupération de la liste des publications depuis Facebook...";
                    });
            return p;
        }
        CollecteResultat res = executions.lire(e, CollecteResultat.class);
        if (Execution.ERREUR.equals(e.getEtatCode())) {
            String erreur = res == null ? "La collecte a été interrompue. Relancez-la."
                    : res.getErreurApi() != null ? res.getErreurApi() : res.getMessage();
            p.setEtape("ERREUR");
            p.setErreur(erreur);
            p.setMessage("Erreur lors de la collecte : " + erreur);
        } else {
            p.setEtape("TERMINE");
            p.setMessage("Collecte terminée avec succès !");
            p.setResultat(res);
        }
        return p;
    }

    private static long millis(OffsetDateTime date) {
        return date == null ? 0 : date.toInstant().toEpochMilli();
    }

    /**
     * Reprend l'id des lignes déjà en base pour les mêmes posts de la page : {@code saveAll}
     * fait alors un UPDATE au lieu d'un INSERT. Retourne le nombre de posts déjà connus.
     */
    private int rattacherAuxLignesExistantes(UUID page, List<DonneesFacebookBrute> brutes,
                                             List<DonneesFacebookEncoded> encoded) {
        List<String> ids = brutes.stream().map(DonneesFacebookBrute::getFbPostId).toList();
        Map<String, Integer> idBrute = new HashMap<>();
        bruteRepo.findByRattachementIdAndFbPostIdIn(page, ids).forEach(b -> idBrute.put(b.getFbPostId(), b.getId()));
        Map<String, Integer> idEncoded = new HashMap<>();
        encodedRepo.findByRattachementIdAndFbPostIdIn(page, ids).forEach(e -> idEncoded.put(e.getFbPostId(), e.getId()));

        brutes.forEach(b -> b.setId(idBrute.get(b.getFbPostId())));
        encoded.forEach(e -> e.setId(idEncoded.get(e.getFbPostId())));
        return idBrute.size();
    }

    private static String writeCsvTrace(Path dir, PageActive page, List<DonneesFacebookBrute> brutes,
                                 List<DonneesFacebookEncoded> encoded,
                                 String since, String until) {
        try {
            String timestamp = LocalDateTime.now().format(FILE_TS);
            String filename  = String.format("trace_collecte_%s_%s_%s.csv", since, until, timestamp);
            Path   csvFile   = dir.resolve(filename);

            try (FileWriter fw = new FileWriter(csvFile.toFile(), StandardCharsets.UTF_8)) {

                fw.write("# Trace de collecte Facebook\n");
                fw.write("# Page : " + page.fbPageId() + "\n");
                fw.write("# Période : " + since + " → " + until + "\n");
                fw.write("# Généré le : " + LocalDateTime.now() + "\n");
                fw.write("# Publications : " + brutes.size() + "\n\n");

                fw.write("## DONNÉES BRUTES\n");
                fw.write(buildBruteCsvHeader() + "\n");
                for (DonneesFacebookBrute b : brutes) {
                    fw.write(bruteToCsvLine(b) + "\n");
                }

                fw.write("\n## DONNÉES ENCODÉES\n");
                fw.write(buildEncodedCsvHeader() + "\n");
                for (DonneesFacebookEncoded e : encoded) {
                    fw.write(encodedToCsvLine(e) + "\n");
                }
            }

            log.info("CSV de trace écrit : {}", csvFile.toAbsolutePath());
            return csvFile.toAbsolutePath().toString();

        } catch (IOException e) {
            log.error("Impossible d'écrire le CSV de trace : {}", e.getMessage());
            return null;
        }
    }

    private static String buildBruteCsvHeader() {
        return String.join(",",
                "id","longueur_message","nb_hashtags","nb_tags",
                "contient_lien_externe","contient_emoji","contient_question",
                "type_post","ratio_image","nb_photos_album","duree_video","longueur_titre_video",
                "jour_semaine","heure_publication","jours_depuis_dernier_post",
                "nb_posts_7j","nb_posts_30j","vues","reactions","commentaires","date_insertion","fb_post_id");
    }

    private static String bruteToCsvLine(DonneesFacebookBrute b) {
        List<String> vals = new ArrayList<>();
        vals.add(csv(b.getId()));
        vals.add(csv(b.getLongueurMessage()));
        vals.add(csv(b.getNbHashtags()));
        vals.add(csv(b.getNbTags()));
        vals.add(csv(b.getContientLienExterne()));
        vals.add(csv(b.getContientEmoji()));
        vals.add(csv(b.getContientQuestion()));
        vals.add(csvStr(b.getTypePost()));
        vals.add(csvStr(b.getRatioImage()));
        vals.add(csv(b.getNbPhotosAlbum()));
        vals.add(csv(b.getDureeVideo()));
        vals.add(csv(b.getLongueurTitreVideo()));
        vals.add(csvStr(b.getJourSemaine()));
        vals.add(csv(b.getHeurePublication()));
        vals.add(csv(b.getJoursDepuisDernierPost()));
        vals.add(csv(b.getNbPosts7j()));
        vals.add(csv(b.getNbPosts30j()));
        vals.add(csv(b.getVues()));
        vals.add(csv(b.getReactions()));
        vals.add(csv(b.getCommentaires()));
        vals.add(csvStr(b.getDateInsertion() != null ? b.getDateInsertion().toString() : null));
        vals.add(csvStr(b.getFbPostId()));
        return String.join(",", vals);
    }

    private static String buildEncodedCsvHeader() {
        return String.join(",",
                "id","longueur_message","nb_hashtags","nb_tags",
                "contient_lien_externe","contient_emoji","contient_question",
                "type_post_photo","type_post_album","type_post_video","type_post_lien","type_post_evenement",
                "ratio_image","nb_photos_album","duree_video","longueur_titre_video",
                "jour_lundi","jour_mardi","jour_mercredi","jour_jeudi","jour_vendredi","jour_samedi",
                "heure_publication","jours_depuis_dernier_post","nb_posts_7j","nb_posts_30j",
                "vues","reactions","commentaires",
                "reactions_classe","commentaires_classe","vues_classe","date_insertion","fb_post_id");
    }

    private static String encodedToCsvLine(DonneesFacebookEncoded e) {
        List<String> vals = new ArrayList<>();
        vals.add(csv(e.getId()));
        vals.add(csv(e.getLongueurMessage()));
        vals.add(csv(e.getNbHashtags()));
        vals.add(csv(e.getNbTags()));
        vals.add(csv(e.getContientLienExterne()));
        vals.add(csv(e.getContientEmoji()));
        vals.add(csv(e.getContientQuestion()));
        vals.add(csv(e.getTypePostPhoto()));
        vals.add(csv(e.getTypePostAlbum()));
        vals.add(csv(e.getTypePostVideo()));
        vals.add(csv(e.getTypePostLien()));
        vals.add(csv(e.getTypePostEvenement()));
        vals.add(csv(e.getRatioImage()));
        vals.add(csv(e.getNbPhotosAlbum()));
        vals.add(csv(e.getDureeVideo()));
        vals.add(csv(e.getLongueurTitreVideo()));
        vals.add(csv(e.getJourLundi()));
        vals.add(csv(e.getJourMardi()));
        vals.add(csv(e.getJourMercredi()));
        vals.add(csv(e.getJourJeudi()));
        vals.add(csv(e.getJourVendredi()));
        vals.add(csv(e.getJourSamedi()));
        vals.add(csv(e.getHeurePublication()));
        vals.add(csv(e.getJoursDepuisDernierPost()));
        vals.add(csv(e.getNbPosts7j()));
        vals.add(csv(e.getNbPosts30j()));
        vals.add(csv(e.getVues()));
        vals.add(csv(e.getReactions()));
        vals.add(csv(e.getCommentaires()));
        vals.add(csvStr(e.getReactionsClasse()));
        vals.add(csvStr(e.getCommentairesClasse()));
        vals.add(csvStr(e.getVuesClasse()));
        vals.add(csvStr(e.getDateInsertion() != null ? e.getDateInsertion().toString() : null));
        vals.add(csvStr(e.getFbPostId()));
        return String.join(",", vals);
    }

    private static String writeEncodedCsvTrace(Path dir, PageActive page, List<DonneesFacebookEncoded> encoded, String since, String until) {
        try {
            String timestamp = LocalDateTime.now().format(FILE_TS);
            String filename  = String.format("trace_encoded_%s_%s_%s.csv", since, until, timestamp);
            Path   csvFile   = dir.resolve(filename);

            try (FileWriter fw = new FileWriter(csvFile.toFile(), StandardCharsets.UTF_8)) {
                fw.write("# Trace données encodées Facebook\n");
                fw.write("# Page : " + page.fbPageId() + "\n");
                fw.write("# Période : " + since + " → " + until + "\n");
                fw.write("# Généré le : " + LocalDateTime.now() + "\n");
                fw.write("# Lignes encodées : " + encoded.size() + "\n\n");

                fw.write(buildEncodedCsvHeader() + "\n");
                for (DonneesFacebookEncoded e : encoded) {
                    fw.write(encodedToCsvLine(e) + "\n");
                }
            }

            log.info("CSV encodé de trace écrit : {}", csvFile.toAbsolutePath());
            return csvFile.toAbsolutePath().toString();

        } catch (IOException e) {
            log.error("Impossible d'écrire le CSV encodé de trace : {}", e.getMessage());
            return null;
        }
    }

    private static String csv(Object v)     { return v == null ? "" : v.toString(); }
    private static String csvStr(String v)  {
        if (v == null) return "\"\"";
        return "\"" + v.replace("\"", "\"\"") + "\"";
    }
}
