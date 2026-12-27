package org.example.vinany.services;

import org.example.vinany.exception.JetonRefuseException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;


@Service
public class FacebookGraphApiService {

    /** Un jeton n'est envoyé qu'à Meta, ou à un serveur de test sur ce poste. */
    private static final String SERVEURS_ADMIS = "https://graph\\.facebook\\.com|http://(localhost|127\\.0\\.0\\.1):\\d{1,5}";

    private final String serveur;
    /** Adresse et version de l'API Graph, par exemple https://graph.facebook.com/v27.0. */
    private final String graphUrl;

    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(15))
            .build();

    public FacebookGraphApiService(@Value("${app.meta.graph-url}") String serveur,
                                   @Value("${app.meta.graph-version}") String version) {
        if (!serveur.matches(SERVEURS_ADMIS)) {
            throw new IllegalStateException("META_GRAPH_URL doit désigner https://graph.facebook.com ou un serveur local.");
        }
        if (!version.matches("v\\d{1,3}\\.\\d{1,2}")) {
            throw new IllegalStateException("META_GRAPH_VERSION doit suivre le format vNN.N.");
        }
        this.serveur = serveur;
        this.graphUrl = serveur + "/" + version;
    }

    /** Appel unique, hors collecte. Lève RefusMeta sans reprendre le message de Meta, qui peut citer un secret. */
    Map<String, Object> appeler(String chemin, Map<String, String> params) {
        return exigerReponse(lireUrl(buildUrl(graphUrl + chemin, params)));
    }

    /** Page suivante d'une liste. Son adresse contient un jeton : elle doit rester chez Meta. */
    Map<String, Object> appelerSuite(String url) {
        if (!url.startsWith(serveur + "/")) throw new RefusMeta("SUITE_INATTENDUE", false);
        return exigerReponse(lireUrl(url));
    }

    private static Map<String, Object> exigerReponse(Map<String, Object> reponse) {
        if (reponse.containsKey("error")) {
            throw new RefusMeta(codeErreur(obj(reponse.get("error"))), estTemporaire(reponse));
        }
        return reponse;
    }

    private static String codeErreur(Map<String, Object> erreur) {
        int code = intOf(erreur.get("code"), 0);
        int sousCode = intOf(erreur.get("error_subcode"), 0);
        return code == 0 ? null : "META_" + code + (sousCode == 0 ? "" : "_" + sousCode);
    }

    static class Json {
        private final String s;
        private int i;
        private Json(String s) { this.s = s; }

        static Object parse(String s) {
            Json p = new Json(s);
            p.skipWs();
            return p.parseValue();
        }

        private void skipWs() {
            while (i < s.length() && Character.isWhitespace(s.charAt(i))) i++;
        }

        private Object parseValue() {
            skipWs();
            char c = s.charAt(i);
            if (c == '{') return parseObject();
            if (c == '[') return parseArray();
            if (c == '"') return parseString();
            if (c == 't') { i += 4; return Boolean.TRUE; }
            if (c == 'f') { i += 5; return Boolean.FALSE; }
            if (c == 'n') { i += 4; return null; }
            return parseNumber();
        }

        private Map<String, Object> parseObject() {
            Map<String, Object> map = new LinkedHashMap<>();
            i++; skipWs();
            if (s.charAt(i) == '}') { i++; return map; }
            while (true) {
                skipWs();
                String key = parseString();
                skipWs(); i++;
                map.put(key, parseValue());
                skipWs();
                char c = s.charAt(i);
                if (c == ',') { i++; continue; }
                i++; break;
            }
            return map;
        }

        private List<Object> parseArray() {
            List<Object> list = new ArrayList<>();
            i++; skipWs();
            if (s.charAt(i) == ']') { i++; return list; }
            while (true) {
                list.add(parseValue());
                skipWs();
                char c = s.charAt(i);
                if (c == ',') { i++; continue; }
                i++; break;
            }
            return list;
        }

        private String parseString() {
            StringBuilder sb = new StringBuilder();
            i++;
            while (s.charAt(i) != '"') {
                char c = s.charAt(i);
                if (c == '\\') {
                    i++;
                    char e = s.charAt(i);
                    switch (e) {
                        case 'n' -> sb.append('\n');
                        case 't' -> sb.append('\t');
                        case 'r' -> sb.append('\r');
                        case 'b' -> sb.append('\b');
                        case 'f' -> sb.append('\f');
                        case '"' -> sb.append('"');
                        case '\\' -> sb.append('\\');
                        case '/' -> sb.append('/');
                        case 'u' -> {
                            sb.append((char) Integer.parseInt(s.substring(i + 1, i + 5), 16));
                            i += 4;
                        }
                        default -> sb.append(e);
                    }
                } else {
                    sb.append(c);
                }
                i++;
            }
            i++;
            return sb.toString();
        }

        private Object parseNumber() {
            int start = i;
            while (i < s.length() && "-+.eE0123456789".indexOf(s.charAt(i)) >= 0) i++;
            return Double.parseDouble(s.substring(start, i));
        }
    }

    @SuppressWarnings("unchecked")
    public static Map<String, Object> obj(Object o) {
        return o == null ? new LinkedHashMap<>() : (Map<String, Object>) o;
    }

    @SuppressWarnings("unchecked")
    public static List<Object> arr(Object o) {
        return o == null ? new ArrayList<>() : (List<Object>) o;
    }

    public static String text(Object o, String def) { return o == null ? def : o.toString(); }
    public static int intOf(Object o, int def)      { return o instanceof Double ? (int)(double)(Double)o : def; }
    public static Double doubleOf(Object o)          { return o instanceof Double ? (Double)o : null; }

    /** Codes d'erreur Graph API temporaires (limite de débit, indisponibilité) : on peut réessayer. */
    private static final java.util.Set<Integer> CODES_TEMPORAIRES = java.util.Set.of(1, 2, 4, 17, 32, 613);
    private static final int MAX_TENTATIVES = 3;

    private Map<String, Object> fetchJson(String url, AccesPage acces) {
        Map<String, Object> derniere = null;
        for (int tentative = 1; tentative <= MAX_TENTATIVES; tentative++) {
            derniere = fetchJsonUneFois(url, acces.jeton());
            if (!derniere.containsKey("error") || !estTemporaire(derniere) || tentative == MAX_TENTATIVES) {
                return derniere;
            }
            try {
                Thread.sleep(2000L * tentative);
            } catch (InterruptedException ie) {
                Thread.currentThread().interrupt();
                return derniere;
            }
        }
        return derniere;
    }

    /** Un jeton refusé en cours de collecte arrête la tâche : continuer écarterait à tort les publications. */
    private Map<String, Object> fetchMesure(String url, AccesPage acces) {
        Map<String, Object> resp = fetchJson(url, acces);
        Map<String, Object> erreur = obj(resp.get("error"));
        if (intOf(erreur.get("code"), 0) == 190) {
            throw new JetonRefuseException("Meta n'accepte plus le jeton : " + text(erreur.get("message"), "jeton refusé"));
        }
        return resp;
    }

    private static boolean estTemporaire(Map<String, Object> resp) {
        Map<String, Object> error = obj(resp.get("error"));
        Object code = error.get("code");
        // Pas de code = erreur réseau ou réponse illisible : on réessaie aussi.
        return !(code instanceof Double d) || CODES_TEMPORAIRES.contains(d.intValue());
    }

    private Map<String, Object> fetchJsonUneFois(String url, String jeton) {
        Map<String, Object> reponse = lireUrl(url);
        Object erreur = reponse.get("error");
        if (erreur instanceof Map<?, ?> e && e.get("message") != null) {
            obj(erreur).put("message", masquer(e.get("message").toString(), jeton));
        }
        return reponse;
    }

    /** Meta et le client HTTP citent parfois l'URL ou le jeton refusé dans leurs messages. */
    static String masquer(String message, String jeton) {
        String propre = message;
        if (jeton != null && !jeton.isBlank()) {
            propre = propre.replace(jeton, "…").replace(URLEncoder.encode(jeton, StandardCharsets.UTF_8), "…");
        }
        return propre.replaceAll("(?i)(access_token|input_token|fb_exchange_token|client_secret|code)=[^&\\s\"]+", "$1=…").replaceAll("\\bEAA[A-Za-z0-9]{8,}", "…");
    }

    private Map<String, Object> lireUrl(String url) {
        try {
            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(30))
                    .GET()
                    .build();
            HttpResponse<String> resp = client.send(req, HttpResponse.BodyHandlers.ofString());
            return obj(Json.parse(resp.body()));
        } catch (Exception e) {
            Map<String, Object> err = new LinkedHashMap<>();
            Map<String, Object> msg = new LinkedHashMap<>();
            msg.put("message", e.getMessage() == null ? "Meta ne répond pas" : e.getMessage());
            err.put("error", msg);
            return err;
        }
    }

    private String buildUrl(String base, Map<String, String> params) {
        StringBuilder query = new StringBuilder();
        for (Map.Entry<String, String> e : params.entrySet()) {
            if (!query.isEmpty()) query.append("&");
            query.append(URLEncoder.encode(e.getKey(), StandardCharsets.UTF_8))
                 .append("=")
                 .append(URLEncoder.encode(e.getValue(), StandardCharsets.UTF_8));
        }
        return query.isEmpty() ? base : base + "?" + query;
    }

    private static Map<String, String> avecJeton(AccesPage acces, String... keyValuePairs) {
        Map<String, String> map = new LinkedHashMap<>();
        for (int k = 0; k < keyValuePairs.length; k += 2) {
            map.put(keyValuePairs[k], keyValuePairs[k + 1]);
        }
        map.put("access_token", acces.jeton());
        return map;
    }

    public static class PostsResult {
        public final List<Map<String, Object>> posts;
        public final String erreur;

        private PostsResult(List<Map<String, Object>> posts, String erreur) {
            this.posts  = posts;
            this.erreur = erreur;
        }
        public static PostsResult ok(List<Map<String, Object>> p) { return new PostsResult(p, null); }
        public static PostsResult err(String msg)                  { return new PostsResult(List.of(), msg); }
        public boolean isOk() { return erreur == null; }
    }

    public PostsResult getPosts(AccesPage acces, String since, String until) {
        return lirePosts(acces, since, until, "50",
                "id,created_time,message,message_tags,"
              + "attachments{media_type,url,title,media{image{height,width}},"
              + "target,subattachments{media_type,target}}");
    }

    /** Identifiants et dates seulement, pour calculer la fréquence de publication. */
    public PostsResult getDates(AccesPage acces, String since, String until) {
        return lirePosts(acces, since, until, "100", "id,created_time");
    }

    private PostsResult lirePosts(AccesPage acces, String since, String until, String limite, String champs) {
        List<Map<String, Object>> posts = new ArrayList<>();
        Map<String, String> params = avecJeton(acces,
                "fields", champs, "since", since, "until", until, "limit", limite);

        String nextUrl = buildUrl(graphUrl + "/" + acces.fbPageId() + "/posts", params);

        while (nextUrl != null) {
            Map<String, Object> resp = fetchJson(nextUrl, acces);
            if (resp.containsKey("error")) {
                String detail = obj(resp.get("error")).getOrDefault("message", resp.get("error")).toString();
                System.err.println("[FacebookGraphApiService] Erreur API posts : " + detail);
                return PostsResult.err(detail);
            }
            for (Object item : arr(resp.get("data"))) posts.add(obj(item));
            Map<String, Object> paging = obj(resp.get("paging"));
            nextUrl = paging.containsKey("next") ? text(paging.get("next"), null) : null;
        }
        return PostsResult.ok(posts);
    }

    public Map<String, Object> testConnexion(AccesPage acces) {
        return fetchJson(buildUrl(graphUrl + "/me", avecJeton(acces, "fields", "id,name")), acces);
    }

    /** Réponse de Meta sur un jeton. INDISPONIBLE ne dit rien du jeton : il ne faut pas l'invalider. */
    public enum Verdict { VALIDE, AUTRE_PAGE, EXPIRE, REVOQUE, DROIT_MANQUANT, INDISPONIBLE }

    /**
     * @param nom        nom renvoyé par Meta, celui de l'autre page ou de la personne pour AUTRE_PAGE
     * @param codeErreur code de Meta sans son message, par exemple META_190_463
     */
    public record Verification(Verdict verdict, String nom, String codeErreur) {}

    /**
     * Vérifie que le jeton est bien celui de la page indiquée. Un seul essai : l'utilisateur attend la réponse.
     * Avec un jeton de page, /me renvoie la page elle-même. Avec un jeton utilisateur, /me renvoie la personne.
     */
    public Verification verifier(AccesPage acces) {
        Map<String, Object> resp = fetchJsonUneFois(
                buildUrl(graphUrl + "/me", avecJeton(acces, "fields", "id,name")), acces.jeton());
        if (resp.containsKey("error")) {
            Map<String, Object> erreur = obj(resp.get("error"));
            int code = intOf(erreur.get("code"), 0);
            int sousCode = intOf(erreur.get("error_subcode"), 0);
            return new Verification(verdict(code, sousCode, estTemporaire(resp)), null, codeErreur(erreur));
        }
        String id = text(resp.get("id"), "");
        String nom = text(resp.get("name"), null);
        if (id.isEmpty()) return new Verification(Verdict.INDISPONIBLE, null, null);
        return new Verification(acces.fbPageId().equals(id) ? Verdict.VALIDE : Verdict.AUTRE_PAGE, nom, null);
    }

    private static Verdict verdict(int code, int sousCode, boolean temporaire) {
        if (temporaire) return Verdict.INDISPONIBLE;
        if (code == 190) return sousCode == 463 ? Verdict.EXPIRE : Verdict.REVOQUE;
        if (code == 10 || (code >= 200 && code <= 299)) return Verdict.DROIT_MANQUANT;
        return Verdict.INDISPONIBLE;
    }

    public Map<String, Object> getVideoInfo(AccesPage acces, String videoId) {
        if (videoId == null) return new LinkedHashMap<>();
        Map<String, String> params = avecJeton(acces, "fields", "length,title,live_status");
        return fetchMesure(buildUrl(graphUrl + "/" + videoId, params), acces);
    }

    /**
     * Mesures d'un post. Une valeur est {@code null} quand l'API ne l'a pas fournie
     * (erreur, permission manquante, métrique absente) : on ne la remplace jamais par 0.
     */
    public record Insights(Double vues, Double reactions, String erreur) {
        public boolean reactionsDisponibles() { return reactions != null; }
    }

    public Insights getInsights(AccesPage acces, String postId) {
        Map<String, String> params = avecJeton(acces, "metric", "post_media_view,post_reactions_by_type_total");
        Map<String, Object> resp = fetchMesure(buildUrl(graphUrl + "/" + postId + "/insights", params), acces);

        if (resp.containsKey("error")) {
            String detail = text(obj(resp.get("error")).get("message"), "erreur inconnue");
            return new Insights(null, null, "insights : " + detail);
        }

        Double vues = null, reactions = null;
        for (Object m : arr(resp.get("data"))) {
            Map<String, Object> metric = obj(m);
            String name = text(metric.get("name"), "");
            List<Object> values = arr(metric.get("values"));
            if (values.isEmpty()) continue;
            Object value = obj(values.get(0)).get("value");
            if ("post_media_view".equals(name) && value instanceof Double d) {
                vues = d;
            } else if ("post_reactions_by_type_total".equals(name) && value instanceof Map<?,?> map) {
                double total = 0;
                for (Object v : map.values()) {
                    if (v instanceof Double d) total += d;
                }
                reactions = total;
            }
        }
        return new Insights(vues, reactions, null);
    }

    /**
     * Nombre de commentaires (réponses incluses), ou {@code null} si l'API a échoué
     * (typiquement une permission manquante) : un échec n'est pas « 0 commentaire ».
     */
    public Integer getCommentsCount(AccesPage acces, String postId) {
        Map<String, String> params = avecJeton(acces, "summary", "true", "filter", "stream", "limit", "0");
        Map<String, Object> resp = fetchMesure(buildUrl(graphUrl + "/" + postId + "/comments", params), acces);
        if (resp.containsKey("error")) {
            System.err.println("[FacebookGraphApiService] Erreur commentaires " + postId + " : "
                    + text(obj(resp.get("error")).get("message"), "erreur inconnue"));
            return null;
        }
        Object total = obj(resp.get("summary")).get("total_count");
        return total instanceof Double d ? d.intValue() : null;
    }
}
