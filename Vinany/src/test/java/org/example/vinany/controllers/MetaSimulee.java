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
        return meta;
    }

    static void oublier() {
        REFUS.clear();
        REFUS_MESURES.clear();
        JETONS_RECUS.clear();
        PUBLICATIONS.clear();
        attente.countDown();
        attente = new CountDownLatch(0);
    }

    static String jeton(String page, String suffixe) {
        return "secret-" + page + "-" + suffixe;
    }

    private static String repondre(String chemin, Map<String, String> parametres) {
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
