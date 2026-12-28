package org.example.vinany.services;

import org.example.vinany.dto.CollecteRequest;
import org.example.vinany.dto.CollecteResultat;
import org.example.vinany.models.DonneesFacebookBrute;
import org.example.vinany.models.DonneesFacebookEncoded;
import org.example.vinany.repositories.DonneesFacebookBruteRepository;
import org.example.vinany.repositories.DonneesFacebookEncodedRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.FileWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;


@Service
public class CollecteService {

    private static final DateTimeFormatter FILE_TS = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");

    private final FacebookGraphApiService            graphApi;
    private final FacebookEncoderService             encoder;
    private final DonneesFacebookBruteRepository     bruteRepo;
    private final DonneesFacebookEncodedRepository   encodedRepo;
    private final CollecteProgressService            progressService;
    private final PremieresHeuresService             premieresHeures;

    @Value("${app.collecte.csv-output-dir:output}")
    private String csvOutputDir;

    /** Posts plus récents que ça : ignorés (réactions et vues pas encore stabilisées). */
    @Value("${app.collecte.age-min-jours:7}")
    private int ageMinJours;

    public CollecteService(FacebookGraphApiService graphApi,
                           FacebookEncoderService encoder,
                           DonneesFacebookBruteRepository bruteRepo,
                           DonneesFacebookEncodedRepository encodedRepo,
                           CollecteProgressService progressService,
                           PremieresHeuresService premieresHeures) {
        this.graphApi        = graphApi;
        this.encoder         = encoder;
        this.bruteRepo       = bruteRepo;
        this.encodedRepo     = encodedRepo;
        this.progressService = progressService;
        this.premieresHeures = premieresHeures;
    }

    public void lancerAsync(CollecteRequest req) {
        java.util.concurrent.CompletableFuture.runAsync(() -> {
            try {
                lancer(req);
            } catch (Exception e) {
                System.err.println("[CollecteService] Erreur lors de la collecte asynchrone : " + e.getMessage());
                progressService.echouer(e.getMessage());
            }
        });
    }

    @Transactional
    public CollecteResultat lancer(CollecteRequest req) {
        String since = req.getSince();
        String until = req.getUntil();

        progressService.demarrer(since, until);
        System.out.printf("[CollecteService] Démarrage collecte : %s → %s%n", since, until);

        try {
            FacebookGraphApiService.PostsResult postsResult = graphApi.getPosts(since, until);

            if (!postsResult.isOk()) {
                CollecteResultat res = new CollecteResultat();
                res.setSince(since);
                res.setUntil(until);
                res.setErreurApi(postsResult.erreur);
                res.setMessage("Erreur lors de l'appel à l'API Facebook : " + postsResult.erreur);
                progressService.echouer(postsResult.erreur);
                return res;
            }

            List<Map<String, Object>> posts = postsResult.posts;
            System.out.printf("[CollecteService] %d publications récupérées.%n", posts.size());

            if (posts.isEmpty()) {
                CollecteResultat res = new CollecteResultat();
                res.setSince(since);
                res.setUntil(until);
                res.setNbPublicationsCollectees(0);
                res.setMessage("Aucune publication trouvée sur la période donnée. Vérifiez le token ou la plage de dates.");
                progressService.echouer("Aucune publication trouvée sur la période donnée. Vérifiez le token ou la plage de dates.");
                return res;
            }

            progressService.setTotal(posts.size());

            List<String> avertissements = new ArrayList<>();
            List<DonneesFacebookBrute> brutes = encoder.buildBruteEntities(posts, (actuel, total) -> {
                progressService.mettreAJour(actuel, total, String.format("%d/%d publications", actuel, total));
            }, avertissements, ageMinJours);
            avertissements.forEach(a -> System.err.println("[CollecteService] " + a));

            if (brutes.isEmpty()) {
                CollecteResultat res = new CollecteResultat();
                res.setSince(since);
                res.setUntil(until);
                res.setNbPublicationsCollectees(posts.size());
                res.setNbPublicationsIgnorees(avertissements.size());
                res.setAvertissements(avertissements);
                res.setMessage("Aucune publication exploitable : toutes ont été ignorées (voir les avertissements).");
                progressService.echouer(res.getMessage());
                return res;
            }

            progressService.setEtape("ENCODAGE", "Encodage des variables numériques et catégorielles...");
            List<DonneesFacebookEncoded> encoded = encoder.buildEncodedEntities(brutes);

            progressService.setEtape("SAUVEGARDE", "Sauvegarde en base de données PostgreSQL (conservation de l'historique)...");
            // Upsert : un post déjà collecté (même fb_post_id) est mis à jour, pas dupliqué.
            int nbMisesAJour = rattacherAuxLignesExistantes(brutes, encoded);
            List<DonneesFacebookBrute>   savedBrutes  = bruteRepo.saveAll(brutes);
            List<DonneesFacebookEncoded> savedEncoded = encodedRepo.saveAll(encoded);

            // Les seuils des classes (faible / moyen / élevé) dépendent de tout l'historique : recalcul global.
            List<DonneesFacebookEncoded> historique = encodedRepo.findAllChronologique();
            org.example.vinany.weka.ClassesFacebook.appliquer(historique);
            encodedRepo.saveAll(historique);

            System.out.printf("[CollecteService] %d lignes brutes + %d lignes encodées sauvegardées en base.%n",
                    savedBrutes.size(), savedEncoded.size());

            progressService.setEtape("SAUVEGARDE", "Lecture des commentaires reçus dans les premières heures...");
            FacebookGraphApiService.PremiersCommentairesResult premiers =
                    graphApi.getPremiersCommentaires(since, until, 24);
            premieresHeures.enregistrer(premiers.publications(), LocalDateTime.now(ZoneOffset.UTC));
            if (premiers.erreur() != null) {
                avertissements.add("Commentaires des premières heures incomplets : " + premiers.erreur());
            }

            progressService.setEtape("GENERATION_CSV", "Génération des fichiers CSV de trace...");
            String csvPath = writeCsvTrace(savedBrutes, savedEncoded, since, until);
            String csvEncodedPath = writeEncodedCsvTrace(savedEncoded, since, until);

            try {
                // Tout l'historique en ordre chronologique (et pas seulement cette collecte).
                WekaEntrainementService.genererCsvEncoded(encodedRepo.findAllChronologique(),
                        bruteRepo.textesParPublication(),
                        premieresHeures.commentairesParPublication(),
                        csvOutputDir + "/features_facebook_encoded.csv");
                System.out.println("[CollecteService] CSV encodé Weka généré : " + csvOutputDir + "/features_facebook_encoded.csv");
            } catch (Exception e) {
                System.err.println("[CollecteService] Impossible de générer features_facebook_encoded.csv : " + e.getMessage());
            }

            CollecteResultat res = new CollecteResultat();
            res.setSince(since);
            res.setUntil(until);
            res.setNbPublicationsCollectees(posts.size());
            res.setNbLignesBrutes(savedBrutes.size());
            res.setNbLignesEncoded(savedEncoded.size());
            res.setNbLignesMisesAJour(nbMisesAJour);
            res.setNbLignesCreees(savedBrutes.size() - nbMisesAJour);
            res.setNbPublicationsIgnorees(posts.size() - brutes.size());
            res.setAvertissements(avertissements);
            res.setCheminCsvTrace(csvPath);
            res.setCheminCsvTraceEncoded(csvEncodedPath);
            res.setMessage("Collecte terminée avec succès.");

            progressService.terminer(res);
            return res;
        } catch (Exception e) {
            progressService.echouer(e.getMessage());
            throw e;
        }
    }

    /**
     * Reprend l'id des lignes déjà en base pour les mêmes posts Facebook : {@code saveAll}
     * fait alors un UPDATE au lieu d'un INSERT. Retourne le nombre de posts déjà connus.
     */
    private int rattacherAuxLignesExistantes(List<DonneesFacebookBrute> brutes,
                                             List<DonneesFacebookEncoded> encoded) {
        List<String> ids = brutes.stream().map(DonneesFacebookBrute::getFbPostId).toList();

        Map<String, Integer> idBrute = new java.util.HashMap<>();
        for (DonneesFacebookBrute b : bruteRepo.findByFbPostIdIn(ids)) idBrute.put(b.getFbPostId(), b.getId());
        Map<String, Integer> idEncoded = new java.util.HashMap<>();
        for (DonneesFacebookEncoded e : encodedRepo.findByFbPostIdIn(ids)) idEncoded.put(e.getFbPostId(), e.getId());

        int connus = 0;
        for (DonneesFacebookBrute b : brutes) {
            Integer id = idBrute.get(b.getFbPostId());
            if (id != null) { b.setId(id); connus++; }
        }
        for (DonneesFacebookEncoded e : encoded) {
            Integer id = idEncoded.get(e.getFbPostId());
            if (id != null) e.setId(id);
        }
        return connus;
    }

    private String writeCsvTrace(List<DonneesFacebookBrute> brutes,
                                 List<DonneesFacebookEncoded> encoded,
                                 String since, String until) {
        try {
            Path dir = Path.of(csvOutputDir);
            Files.createDirectories(dir);

            String timestamp = LocalDateTime.now().format(FILE_TS);
            String filename  = String.format("trace_collecte_%s_%s_%s.csv", since, until, timestamp);
            Path   csvFile   = dir.resolve(filename);

            try (FileWriter fw = new FileWriter(csvFile.toFile(), StandardCharsets.UTF_8)) {

                fw.write("# Trace de collecte Facebook\n");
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

            System.out.println("[CollecteService] CSV de trace écrit : " + csvFile.toAbsolutePath());
            return csvFile.toAbsolutePath().toString();

        } catch (IOException e) {
            System.err.println("[CollecteService] Impossible d'écrire le CSV de trace : " + e.getMessage());
            return null;
        }
    }

    private static String buildBruteCsvHeader() {
        return String.join(",",
                "id","longueur_message","nb_hashtags","nb_tags",
                "contient_lien_externe","contient_emoji","contient_question",
                "type_post","ratio_image","nb_photos_album","duree_video","longueur_titre_video",
                "jour_semaine","heure_publication","jours_depuis_dernier_post",
                "nb_posts_7j","nb_posts_30j","vues","reactions","commentaires","date_insertion",
                "reel","vues_sponsorisees");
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
        vals.add(csv(b.getReel()));
        vals.add(csv(b.getVuesSponsorisees()));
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
                "reactions_classe","commentaires_classe","vues_classe","date_insertion",
                "reel","sans_texte","nb_emojis","nb_sauts_ligne","nb_exclamations","part_majuscules","nb_chiffres",
                "sponsorisee");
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
        vals.add(csv(e.getReel()));
        vals.add(csv(e.getSansTexte()));
        vals.add(csv(e.getNbEmojis()));
        vals.add(csv(e.getNbSautsLigne()));
        vals.add(csv(e.getNbExclamations()));
        vals.add(csv(e.getPartMajuscules()));
        vals.add(csv(e.getNbChiffres()));
        vals.add(csv(e.getSponsorisee()));
        return String.join(",", vals);
    }

    private String writeEncodedCsvTrace(List<DonneesFacebookEncoded> encoded, String since, String until) {
        try {
            Path dir = Path.of(csvOutputDir);
            Files.createDirectories(dir);
            String timestamp = LocalDateTime.now().format(FILE_TS);
            String filename  = String.format("trace_encoded_%s_%s_%s.csv", since, until, timestamp);
            Path   csvFile   = dir.resolve(filename);

            try (FileWriter fw = new FileWriter(csvFile.toFile(), StandardCharsets.UTF_8)) {
                fw.write("# Trace données encodées Facebook\n");
                fw.write("# Période : " + since + " → " + until + "\n");
                fw.write("# Généré le : " + LocalDateTime.now() + "\n");
                fw.write("# Lignes encodées : " + encoded.size() + "\n\n");

                fw.write(buildEncodedCsvHeader() + "\n");
                for (DonneesFacebookEncoded e : encoded) {
                    fw.write(encodedToCsvLine(e) + "\n");
                }
            }

            System.out.println("[CollecteService] CSV encodé de trace écrit : " + csvFile.toAbsolutePath());
            return csvFile.toAbsolutePath().toString();

        } catch (IOException e) {
            System.err.println("[CollecteService] Impossible d'écrire le CSV encodé de trace : " + e.getMessage());
            return null;
        }
    }

    private static String csv(Object v)     { return v == null ? "" : v.toString(); }
    private static String csvStr(String v)  {
        if (v == null) return "\"\"";
        return "\"" + v.replace("\"", "\"\"") + "\"";
    }
}
