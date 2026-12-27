package org.example.vinany.controllers;

import com.sun.net.httpserver.HttpServer;

import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.*;

/** Serveur local à la place de Meta. Un jeton simulé contient l'identifiant de sa page : secret-page-suffixe. */
final class MetaSimulee {

    /** Code et sous-code d'erreur renvoyés pour un jeton. */
    static final Map<String, int[]> REFUS = new ConcurrentHashMap<>();
    /** Mêmes refus, limités aux mesures d'une publication. */
    static final Map<String, int[]> REFUS_MESURES = new ConcurrentHashMap<>();
    static final Set<String> JETONS_RECUS = ConcurrentHashMap.newKeySet();
    /** Jours de publication d'une page, à 08:00 UTC. Une seule publication par défaut. */
    static final Map<String, List<LocalDate>> PUBLICATIONS = new ConcurrentHashMap<>();
    /** Retient les listes de publications tant que le verrou n'est pas ouvert. */
    static volatile CountDownLatch attente = new CountDownLatch(0);

    // Application du pilote et consentements.
    static final String APPLICATION = "111111111111";
    static final String CLE_APPLICATION = "cle-tres-confidentielle";
    /** Pages accordées pour un code. Un code ne sert qu'une fois. */
    static final Map<String, List<String>> CODES = new ConcurrentHashMap<>();
    static final Set<String> DROITS_REFUSES = ConcurrentHashMap.newKeySet();
    /** Diagnostic d'un jeton. Sans entrée, Meta refuse de le donner. */
    static final Map<String, String> DIAGNOSTICS = new ConcurrentHashMap<>();
    static volatile boolean diagnosticEnPanne;
    static final List<String> CHEMINS = new CopyOnWriteArrayList<>();
    private static final Map<String, List<String>> PERSONNES = new ConcurrentHashMap<>();
    private static volatile String adresse;

    private MetaSimulee() {
    }

    static HttpServer demarrer() throws Exception {
        HttpServer meta = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        meta.setExecutor(Executors.newCachedThreadPool(t -> {
            Thread fil = new Thread(t);
            fil.setDaemon(true);
            return fil;
        }));
        meta.createContext("/", echange -> {
            Map<String, String> parametres = new HashMap<>();
            for (String p : echange.getRequestURI().getRawQuery().split("&")) {
                String[] paire = p.split("=", 2);
                parametres.put(paire[0], URLDecoder.decode(paire[1], StandardCharsets.UTF_8));
            }
            byte[] corps = repondre(echange.getRequestURI().getPath(), parametres).getBytes(StandardCharsets.UTF_8);
            echange.sendResponseHeaders(200, corps.length);
            echange.getResponseBody().write(corps);
            echange.close();
        });
        meta.start();
        adresse = "http://127.0.0.1:" + meta.getAddress().getPort();
        return meta;
    }

    static void oublier() {
        REFUS.clear();
        REFUS_MESURES.clear();
        JETONS_RECUS.clear();
        PUBLICATIONS.clear();
        CODES.clear();
        DROITS_REFUSES.clear();
        DIAGNOSTICS.clear();
        CHEMINS.clear();
        PERSONNES.clear();
        diagnosticEnPanne = false;
        attente.countDown();
        attente = new CountDownLatch(0);
    }

    static String jeton(String page, String suffixe) {
        return "secret-" + page + "-" + suffixe;
    }

    /** Diagnostic favorable, sans échéance, avec une fin d'accès aux données. page : seule page couverte par les droits. */
    static String diagnostic(String application, String page, String... droits) {
        String liste = String.join("\",\"", droits);
        StringJoiner parPage = new StringJoiner(",", "[", "]");
        for (String d : droits) parPage.add("{\"scope\":\"" + d + "\",\"target_ids\":[\"" + page + "\"]}");
        return "{\"data\":{\"app_id\":\"" + application + "\",\"type\":\"PAGE\",\"is_valid\":true,\"issued_at\":1767225600,"
                + "\"expires_at\":0,\"data_access_expires_at\":1774612715,\"scopes\":[\"" + liste + "\"],"
                + "\"granular_scopes\":" + parPage + "}}";
    }

    private static final String REFUS_GENERAL = "{\"error\":{\"message\":\"Refus\",\"code\":100}}";

    private static String echangerCode(Map<String, String> p) {
        if (!APPLICATION.equals(p.get("client_id")) || !CLE_APPLICATION.equals(p.get("client_secret"))) return REFUS_GENERAL;
        if (p.containsKey("fb_exchange_token")) {
            String court = p.get("fb_exchange_token");
            if (!PERSONNES.containsKey(court)) return REFUS_GENERAL;
            PERSONNES.put("long-" + court, PERSONNES.remove(court));
            return "{\"access_token\":\"long-" + court + "\"}";
        }
        List<String> pages = p.get("redirect_uri").endsWith("/facebook/retour") ? CODES.remove(p.get("code")) : null;
        if (pages == null) return REFUS_GENERAL;
        PERSONNES.put("personne-" + p.get("code"), pages);
        return "{\"access_token\":\"personne-" + p.get("code") + "\",\"expires_in\":3600}";
    }

    /** Une page par réponse, pour éprouver la pagination. */
    private static String comptes(Map<String, String> p) {
        List<String> pages = PERSONNES.get(p.get("access_token"));
        int rang = Integer.parseInt(p.getOrDefault("after", "0"));
        if (rang >= pages.size()) return "{\"data\":[]}";
        String page = pages.get(rang);
        String suite = rang + 1 == pages.size() ? "" : ",\"paging\":{\"next\":\"" + adresse
                + "/v27.0/me/accounts?access_token=" + p.get("access_token") + "&after=" + (rang + 1) + "\"}";
        return "{\"data\":[{\"id\":\"" + page + "\",\"name\":\"Page " + page + "\",\"tasks\":[\"ANALYZE\"],"
                + "\"access_token\":\"" + jeton(page, "fb") + "\"}]" + suite + "}";
    }

    private static String repondre(String chemin, Map<String, String> parametres) {
        CHEMINS.add(chemin);
        switch (chemin) {
            case "/v27.0/oauth/access_token" -> {
                return echangerCode(parametres);
            }
            case "/v27.0/me/accounts" -> {
                return comptes(parametres);
            }
            case "/v27.0/me/permissions" -> {
                StringJoiner droits = new StringJoiner(",", "{\"data\":[", "]}");
                for (String d : List.of("pages_show_list", "pages_read_engagement", "pages_read_user_content", "read_insights")) {
                    droits.add("{\"permission\":\"" + d + "\",\"status\":\"" + (DROITS_REFUSES.contains(d) ? "declined" : "granted") + "\"}");
                }
                return droits.toString();
            }
            case "/v27.0/debug_token" -> {
                if (diagnosticEnPanne) return "{\"error\":{\"message\":\"Panne\",\"code\":2}}";
                return DIAGNOSTICS.getOrDefault(parametres.get("input_token"), REFUS_GENERAL);
            }
            default -> {
            }
        }
        String jeton = parametres.get("access_token");
        JETONS_RECUS.add(jeton);
        if (REFUS.containsKey(jeton)) return refuser(jeton, REFUS.get(jeton));
        String page = jeton.split("-")[1];
        if (chemin.equals("/v27.0/me")) return "{\"id\":\"" + page + "\",\"name\":\"Page " + page + "\"}";
        if (chemin.endsWith("/posts")) return publications(page, parametres);
        if (REFUS_MESURES.containsKey(jeton)) return refuser(jeton, REFUS_MESURES.get(jeton));
        int numero = Integer.parseInt(chemin.replaceAll(".*_(\\d+)/.*", "$1"));
        if (chemin.endsWith("/insights")) {
            return "{\"data\":[{\"name\":\"post_media_view\",\"values\":[{\"value\":" + (10 + numero * 7 % 90) + "}]},"
                    + "{\"name\":\"post_reactions_by_type_total\",\"values\":[{\"value\":{\"like\":" + (3 + numero * 5 % 40) + "}}]}]}";
        }
        return "{\"summary\":{\"total_count\":" + (2 + numero % 6) + "}}";
    }

    private static String refuser(String jeton, int[] refus) {
        return "{\"error\":{\"message\":\"Refus de " + jeton + "\",\"code\":" + refus[0]
                + ",\"error_subcode\":" + refus[1] + "}}";
    }

    private static String publications(String page, Map<String, String> parametres) {
        try {
            attente.await(20, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        LocalDate debut = LocalDate.parse(parametres.get("since"));
        LocalDate fin = LocalDate.parse(parametres.get("until"));
        List<LocalDate> jours = PUBLICATIONS.getOrDefault(page, List.of(LocalDate.of(2026, 1, 5)));
        StringJoiner data = new StringJoiner(",", "{\"data\":[", "]}");
        for (int i = jours.size(); i > 0; i--) {
            LocalDate jour = jours.get(i - 1);
            if (jour.isBefore(debut) || jour.isAfter(fin)) continue;
            data.add("{\"id\":\"" + page + "_" + i + "\",\"created_time\":\"" + jour
                    + "T08:00:00+0000\",\"message\":\"" + "Bonjour ".repeat(1 + i % 9) + "\"}");
        }
        return data.toString();
    }
}
