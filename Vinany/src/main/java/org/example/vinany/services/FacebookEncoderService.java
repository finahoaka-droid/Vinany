package org.example.vinany.services;

import org.example.vinany.models.DonneesFacebookBrute;
import org.example.vinany.models.DonneesFacebookEncoded;
import org.example.vinany.weka.StyleTexte;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.example.vinany.services.FacebookGraphApiService.*;


@Service
public class FacebookEncoderService {

    private static final Pattern HASHTAG_PATTERN = Pattern.compile("#\\w+");
    /** Un lien dans le texte du post (même règle que la simulation côté frontend : http(s):// ou www.). */
    private static final Pattern URL_PATTERN = Pattern.compile("(?i)(?:https?://|www\\.)\\S+");
    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ssZ");

    private final FacebookGraphApiService graphApi;
    /**
     * Fuseau dans lequel le jour, l'heure et les écarts en jours sont calculés. L'API renvoie les dates en
     * UTC ; la page publie en heure locale (Madagascar : UTC+3, sans heure d'été), et c'est cette heure
     * que l'on saisit à la simulation. Le fuseau se règle par {@code app.collecte.fuseau-horaire}.
     */
    private final ZoneId fuseau;

    public FacebookEncoderService(FacebookGraphApiService graphApi,
                                  @Value("${app.collecte.fuseau-horaire:Indian/Antananarivo}") String fuseau) {
        this.graphApi = graphApi;
        this.fuseau = ZoneId.of(fuseau);
    }

    /** Date de publication convertie du décalage reçu de l'API (+0000) vers le fuseau local. */
    static ZonedDateTime enHeureLocale(OffsetDateTime publication, ZoneId fuseau) {
        return publication.atZoneSameInstant(fuseau);
    }

    public List<DonneesFacebookBrute> buildBruteEntities(List<Map<String, Object>> posts) {
        return buildBruteEntities(posts, null, new ArrayList<>(), 0);
    }

    /**
     * @param avertissements reçoit une ligne par post ignoré, avec la raison (jamais de zéro silencieux)
     * @param ageMinJours    les posts publiés depuis moins de ce nombre de jours sont ignorés :
     *                       leurs réactions et leurs vues ne sont pas encore stabilisées
     */
    public List<DonneesFacebookBrute> buildBruteEntities(List<Map<String, Object>> posts,
                                                         java.util.function.BiConsumer<Integer, Integer> onProgress,
                                                         List<String> avertissements,
                                                         int ageMinJours) {
        return buildBruteEntities(posts, onProgress, avertissements, ageMinJours, id -> true);
    }

    /**
     * @param aLire publications dont on veut les mesures. Les autres comptent dans le rythme de la page, sans
     *              appel supplémentaire à Facebook
     */
    List<DonneesFacebookBrute> buildBruteEntities(List<Map<String, Object>> posts,
                                                  java.util.function.BiConsumer<Integer, Integer> onProgress,
                                                  List<String> avertissements,
                                                  int ageMinJours,
                                                  java.util.function.Predicate<String> aLire) {
        List<Map<String, Object>> sorted = new ArrayList<>(posts);
        sorted.sort(Comparator.comparing(p -> text(p.get("created_time"), "")));

        List<LocalDate> dates = new ArrayList<>();
        for (Map<String, Object> p : sorted) {
            dates.add(enHeureLocale(OffsetDateTime.parse(text(p.get("created_time"), ""), DT_FMT), fuseau)
                    .toLocalDate());
        }

        List<DonneesFacebookBrute> result = new ArrayList<>();
        int n = sorted.size();
        for (int i = 0; i < n; i++) {
            Map<String, Object> post = sorted.get(i);
            if (!aLire.test(text(post.get("id"), ""))) continue;
            int currentNum = i + 1;
            System.out.printf("[%d/%d] Traitement brut du post %s%n", currentNum, n, text(post.get("id"), ""));
            if (onProgress != null) {
                onProgress.accept(currentNum, n);
            }

            LocalDate current = dates.get(i);
            Integer joursDepuisDernierPost = i == 0 ? null
                    : (int) ChronoUnit.DAYS.between(dates.get(i - 1), current);

            int nbPosts7j = 0;
            int nbPosts30j = 0;
            for (int j = 0; j < i; j++) {
                long diff = ChronoUnit.DAYS.between(dates.get(j), current);
                if (diff <= 7)  nbPosts7j++;
                if (diff <= 30) nbPosts30j++;
            }

            String postId = text(post.get("id"), "");
            long age = ChronoUnit.DAYS.between(current, LocalDate.now(fuseau));
            if (age < ageMinJours) {
                avertissements.add("Post " + postId + " ignoré : publié il y a " + age
                        + " jour(s), mesures pas encore stabilisées (minimum " + ageMinJours + ").");
                continue;
            }

            DonneesFacebookBrute brute = toBruteEntity(post, joursDepuisDernierPost, nbPosts7j, nbPosts30j, avertissements);
            if (brute != null) result.add(brute);
        }
        return result;
    }

    /** Retourne {@code null} (et ajoute un avertissement) si une mesure n'a pas pu être lue. */
    private DonneesFacebookBrute toBruteEntity(Map<String, Object> post, Integer joursDepuisDernierPost,
                                               int nbPosts7j, int nbPosts30j, List<String> avertissements) {
        String postId = text(post.get("id"), "");
        OffsetDateTime dt = OffsetDateTime.parse(text(post.get("created_time"), ""), DT_FMT);
        ZonedDateTime local = enHeureLocale(dt, fuseau);
        String message = text(post.get("message"), "");

        ContentInfo content = analyzeContent(post);
        if (content.erreur != null) {
            avertissements.add("Post " + postId + " ignoré : " + content.erreur);
            return null;
        }

        FacebookGraphApiService.Insights insights = graphApi.getInsights(postId);
        if (!insights.reactionsDisponibles()) {
            avertissements.add("Post " + postId + " ignoré : réactions indisponibles"
                    + (insights.erreur() != null ? " (" + insights.erreur() + ")" : " (métrique absente)") + ".");
            return null;
        }
        // Des vues absentes restent NULL sans écarter le post, vidéos comprises : avant 2025, Meta ne les
        // fournit pas toujours et l'apprentissage des vues ne les utilise pas. Réactions et commentaires servent.
        Integer commentairesApi = graphApi.getCommentsCount(postId);
        if (commentairesApi == null) {
            avertissements.add("Post " + postId + " ignoré : nombre de commentaires indisponible "
                    + "(vérifier la permission pages_read_user_content).");
            return null;
        }

        double reactions = insights.reactions();
        int commentaires = commentairesApi;
        Double vuesFinales = insights.vues();

        DonneesFacebookBrute e = new DonneesFacebookBrute();
        e.setLongueurMessage(message.length());
        e.setNbHashtags(countHashtags(message));
        e.setNbTags(countTags(post));
        e.setContientLienExterne(containsExternalLink(post) || URL_PATTERN.matcher(message).find());
        e.setContientEmoji(StyleTexte.compterEmojis(message) > 0);
        e.setContientQuestion(message.contains("?"));
        e.setTypePost(content.typePost);
        e.setRatioImage(content.ratioImage);
        e.setNbPhotosAlbum(content.nbPhotosAlbum);
        e.setDureeVideo(content.dureeVideo);
        e.setLongueurTitreVideo(content.longueurTitreVideo);
        e.setJourSemaine(local.getDayOfWeek().getDisplayName(TextStyle.FULL, Locale.FRENCH));
        e.setHeurePublication(local.getHour());
        e.setJoursDepuisDernierPost(joursDepuisDernierPost);
        e.setNbPosts7j(nbPosts7j);
        e.setNbPosts30j(nbPosts30j);
        e.setVues(vuesFinales);
        e.setReactions(reactions);
        e.setCommentaires(commentaires);
        e.setDateInsertion(LocalDateTime.now());
        e.setFbPostId(postId);
        e.setMessage(message);
        e.setReel("video".equals(content.typePost) && text(post.get("permalink_url"), "").contains("/reel/"));
        e.setVuesSponsorisees(vuesFinales == null ? null : graphApi.getVuesSponsorisees(postId));
        e.setDatePublication(dt.withOffsetSameInstant(ZoneOffset.UTC).toLocalDateTime());
        return e;
    }

    public List<DonneesFacebookEncoded> buildEncodedEntities(List<DonneesFacebookBrute> brutes) {
        List<DonneesFacebookEncoded> result = new ArrayList<>();
        if (brutes == null || brutes.isEmpty()) {
            return result;
        }

        for (DonneesFacebookBrute b : brutes) {
            result.add(toEncodedEntity(b));
        }
        // Classes faible / moyen / élevé : calculées ici sur ce lot, puis recalculées
        // sur tout l'historique par CollecteService et à l'entraînement.
        org.example.vinany.weka.ClassesFacebook.appliquer(result);
        return result;
    }

    private DonneesFacebookEncoded toEncodedEntity(DonneesFacebookBrute b) {
        DonneesFacebookEncoded e = new DonneesFacebookEncoded();
        e.setLongueurMessage(toDouble(b.getLongueurMessage()));
        e.setNbHashtags(toDouble(b.getNbHashtags()));
        e.setNbTags(toDouble(b.getNbTags()));
        e.setContientLienExterne(encodeBoolean(b.getContientLienExterne()));
        e.setContientEmoji(encodeBoolean(b.getContientEmoji()));
        e.setContientQuestion(encodeBoolean(b.getContientQuestion()));

        String tp = b.getTypePost() != null ? b.getTypePost() : "";
        e.setTypePostPhoto(oneHot(tp, "photo"));
        e.setTypePostAlbum(oneHot(tp, "album"));
        e.setTypePostVideo(oneHot(tp, "video"));
        e.setTypePostLien(oneHot(tp, "lien"));
        e.setTypePostEvenement(oneHot(tp, "evenement"));

        e.setRatioImage(encodeRatioImage(b.getRatioImage()));
        // Non applicable (pas un album / une vidéo) = 0, jamais « manquant » : identique à la prédiction.
        e.setNbPhotosAlbum(orZero(toDouble(b.getNbPhotosAlbum())));
        e.setDureeVideo(orZero(b.getDureeVideo()));
        e.setLongueurTitreVideo(orZero(toDouble(b.getLongueurTitreVideo())));

        String jour = b.getJourSemaine() != null ? b.getJourSemaine().toLowerCase() : "";
        e.setJourLundi(oneHot(jour, "lundi"));
        e.setJourMardi(oneHot(jour, "mardi"));
        e.setJourMercredi(oneHot(jour, "mercredi"));
        e.setJourJeudi(oneHot(jour, "jeudi"));
        e.setJourVendredi(oneHot(jour, "vendredi"));
        e.setJourSamedi(oneHot(jour, "samedi"));

        e.setHeurePublication(toDouble(b.getHeurePublication()));
        e.setJoursDepuisDernierPost(org.example.vinany.weka.FacebookEncoder
                .encoderJoursDepuisDernierPost(toDouble(b.getJoursDepuisDernierPost())));
        e.setNbPosts7j(toDouble(b.getNbPosts7j()));
        e.setNbPosts30j(toDouble(b.getNbPosts30j()));
        e.setVues(b.getVues());
        e.setReactions(b.getReactions());
        e.setCommentaires(toDouble(b.getCommentaires()));
        e.setDateInsertion(LocalDateTime.now());
        e.setFbPostId(b.getFbPostId());
        e.setDatePublication(b.getDatePublication());

        // NULL = information pas encore collectée, jamais lue comme 0.
        e.setReel(b.getReel() == null ? null : encodeBoolean(b.getReel()));
        e.setSponsorisee(b.getVuesSponsorisees() == null ? null : encodeBoolean(b.getVuesSponsorisees() > 0));
        e.setSansTexte(b.getLongueurMessage() == null ? null : encodeBoolean(b.getLongueurMessage() == 0));
        Map<String, Double> style = StyleTexte.mesurer(b.getMessage());
        e.setNbEmojis(style.get("nb_emojis"));
        e.setNbSautsLigne(style.get("nb_sauts_ligne"));
        e.setNbExclamations(style.get("nb_exclamations"));
        e.setPartMajuscules(style.get("part_majuscules"));
        e.setNbChiffres(style.get("nb_chiffres"));
        return e;
    }

    private ContentInfo analyzeContent(Map<String, Object> post) {
        ContentInfo info = new ContentInfo();
        List<Object> data = arr(obj(post.get("attachments")).get("data"));
        if (data.isEmpty()) return info;

        Map<String, Object> first = obj(data.get(0));
        String mediaType = text(first.get("media_type"), "");
        switch (mediaType) {
            case "album" -> fillAlbumInfo(first, info);
            case "video" -> { info.typePost = "video"; fillVideoInfo(first, info); }
            case "photo" -> { info.typePost = "photo"; fillPhotoRatio(first, info); }
            case "link"  -> info.typePost = "lien";
            case "event" -> info.typePost = "evenement";
            default      -> info.typePost = mediaType.isEmpty() ? "texte" : mediaType;
        }
        return info;
    }

    private void fillAlbumInfo(Map<String, Object> first, ContentInfo info) {
        info.typePost = "album";
        int nb = 0;
        for (Object it : arr(obj(first.get("subattachments")).get("data"))) {
            if ("photo".equals(text(obj(it).get("media_type"), ""))) nb++;
        }
        info.nbPhotosAlbum = nb;
    }

    private void fillVideoInfo(Map<String, Object> attachment, ContentInfo info) {
        String videoId = text(obj(attachment.get("target")).get("id"), null);
        Map<String, Object> videoData = graphApi.getVideoInfo(videoId);
        if (videoData.containsKey("error") || doubleOf(videoData.get("length")) == null) {
            info.erreur = "infos de la vidéo indisponibles ("
                    + text(obj(videoData.get("error")).get("message"), "durée absente") + ")";
            return;
        }
        info.dureeVideo = doubleOf(videoData.get("length"));
        info.longueurTitreVideo = text(videoData.get("title"), "").length();
    }

    private void fillPhotoRatio(Map<String, Object> attachment, ContentInfo info) {
        Map<String, Object> image = obj(obj(attachment.get("media")).get("image"));
        Double w = doubleOf(image.get("width"));
        Double h = doubleOf(image.get("height"));
        if (w != null && h != null && h != 0.0) {
            info.ratioImage = simplifierRatio(w.intValue(), h.intValue());
        }
    }

    private static String simplifierRatio(int l, int h) {
        int d = pgcd(l, h);
        return (l / d) + ":" + (h / d);
    }

    private static int pgcd(int a, int b) { return b == 0 ? a : pgcd(b, a % b); }

    private static boolean containsExternalLink(Map<String, Object> post) {
        for (Object it : arr(obj(post.get("attachments")).get("data"))) {
            Map<String, Object> att = obj(it);
            if ("link".equals(text(att.get("media_type"), "")) && att.get("url") != null) return true;
        }
        return false;
    }

    private static int countHashtags(String msg) {
        if (msg == null) return 0;
        Matcher m = HASHTAG_PATTERN.matcher(msg);
        int c = 0;
        while (m.find()) c++;
        return c;
    }

    private static int countTags(Map<String, Object> post) {
        Object rawTags = post.get("message_tags");
        int total = 0;
        if (rawTags instanceof Map<?, ?> map) {
            for (Object v : map.values()) {
                if (v instanceof List<?> l) total += l.size();
            }
        } else if (rawTags instanceof List<?> l) {
            total = l.size();
        }
        return total;
    }

    private static Double orZero(Double v) { return v == null ? 0.0 : v; }

    private static Double toDouble(Integer v) { return v == null ? null : v.doubleValue(); }

    private static double encodeBoolean(Boolean b) { return Boolean.TRUE.equals(b) ? 1.0 : 0.0; }

    private static double oneHot(String val, String cat) { return cat.equals(val) ? 1.0 : 0.0; }

    private static Double encodeRatioImage(String val) {
        if (val == null || val.isEmpty() || !val.contains(":")) return 0.0;
        try {
            String[] parts = val.split(":");
            double l = Double.parseDouble(parts[0]);
            double h = Double.parseDouble(parts[1]);
            if (h == 0 || l == 0) return 0.0;
            return Math.log(l / h);
        } catch (Exception e) {
            return 0.0;
        }
    }

    static class ContentInfo {
        String  typePost          = "texte";
        String  ratioImage        = null;
        Integer nbPhotosAlbum     = null;
        Double  dureeVideo        = null;
        Integer longueurTitreVideo = null;
        /** Renseigné quand une donnée indispensable du contenu n'a pas pu être lue. */
        String  erreur            = null;
    }
}
