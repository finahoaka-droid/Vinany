package org.example.vinany.services;

import org.springframework.stereotype.Service;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.example.vinany.services.FacebookGraphApiService.arr;
import static org.example.vinany.services.FacebookGraphApiService.obj;
import static org.example.vinany.services.FacebookGraphApiService.text;

/** Échanges avec Meta au nom de l'application du pilote : consentement, liste des pages et diagnostic d'un jeton. */
@Service
public class ConnexionMeta {

    public static final List<String> PERMISSIONS =
            List.of("pages_show_list", "pages_read_engagement", "pages_read_user_content", "read_insights");
    /** pages_show_list sert seulement à choisir une page. */
    public static final List<String> PERMISSIONS_COLLECTE = PERMISSIONS.subList(1, PERMISSIONS.size());

    /** Tâche nécessaire pour lire les statistiques d'une page. */
    private static final String TACHE_ANALYSE = "ANALYZE";
    private static final int PAGES_DE_RESULTATS_MAX = 50;

    private final FacebookGraphApiService graphApi;
    private final ApplicationMeta application;

    public ConnexionMeta(FacebookGraphApiService graphApi, ApplicationMeta application) {
        this.graphApi = graphApi;
        this.application = application;
    }

    /** Page accordée par l'utilisateur, avec son jeton. Reste côté serveur. */
    public record PageAccordee(String fbPageId, String nom, String jeton, boolean analyse) {
        /** Le jeton ne doit pas apparaître dans un journal. */
        @Override
        public String toString() {
            return "PageAccordee[" + fbPageId + "]";
        }
    }

    public record Consentement(List<PageAccordee> pages, List<String> droitsRefuses) {
    }

    /** rerequest : Meta redemande les droits refusés la fois précédente. */
    public String adresseConsentement(String etat) {
        return application.dialogue() + "?client_id=" + application.id()
                + "&redirect_uri=" + encoder(application.retour())
                + "&state=" + encoder(etat)
                + "&response_type=code&auth_type=rerequest"
                + "&scope=" + encoder(String.join(",", PERMISSIONS));
    }

    /** Échange le code reçu contre la liste des pages. Le jeton de la personne n'est jamais conservé. */
    public Consentement echanger(String code) {
        String court = jetonDe(graphApi.appeler("/oauth/access_token", Map.of(
                "client_id", application.id(), "client_secret", application.secret(),
                "redirect_uri", application.retour(), "code", code)));
        String personne = jetonDe(graphApi.appeler("/oauth/access_token", Map.of(
                "grant_type", "fb_exchange_token", "client_id", application.id(),
                "client_secret", application.secret(), "fb_exchange_token", court)));
        return new Consentement(pages(personne), droitsRefuses(personne));
    }

    /**
     * Interroge Meta sur un jeton. L'application du pilote d'abord, puis le jeton lui-même :
     * Meta l'accepte si la personne qui l'a créé administre l'application émettrice.
     *
     * @return ABSENT si Meta ne permet pas ce diagnostic, par exemple pour un jeton d'une autre application
     * @throws RefusMeta si Meta ne répond pas
     */
    public DiagnosticJeton diagnostiquer(AccesPage acces) {
        List<String> autorisations = application.estConfiguree()
                ? List.of(application.jeton(), acces.jeton()) : List.of(acces.jeton());
        for (String autorisation : autorisations) {
            try {
                Map<String, Object> data = obj(graphApi.appeler("/debug_token",
                        Map.of("input_token", acces.jeton(), "access_token", autorisation)).get("data"));
                if (data.get("app_id") != null) return lire(data, acces.fbPageId());
            } catch (RefusMeta e) {
                if (e.isTemporaire()) throw e;
            }
        }
        return DiagnosticJeton.ABSENT;
    }

    /** Le jeton vient de l'application du pilote. */
    public boolean estDeLApplication(DiagnosticJeton d) {
        return application.id().equals(d.application());
    }

    private static DiagnosticJeton lire(Map<String, Object> data, String fbPageId) {
        Set<String> droits = new LinkedHashSet<>();
        for (Object droit : arr(data.get("scopes"))) droits.add(droit.toString());
        // Un droit peut être limité à certaines pages, choisies pendant le consentement.
        for (Object o : arr(data.get("granular_scopes"))) {
            Map<String, Object> droit = obj(o);
            List<Object> cibles = arr(droit.get("target_ids"));
            if (!cibles.isEmpty() && !cibles.contains(fbPageId)) droits.remove(text(droit.get("scope"), ""));
        }
        return new DiagnosticJeton(Boolean.TRUE.equals(data.get("is_valid")), text(data.get("app_id"), null),
                date(data.get("issued_at")), date(data.get("expires_at")), date(data.get("data_access_expires_at")), droits);
    }

    private List<PageAccordee> pages(String personne) {
        List<PageAccordee> pages = new ArrayList<>();
        Map<String, Object> reponse = graphApi.appeler("/me/accounts",
                Map.of("fields", "id,name,tasks,access_token", "limit", "100", "access_token", personne));
        for (int n = 1; ; n++) {
            for (Object o : arr(reponse.get("data"))) {
                Map<String, Object> page = obj(o);
                String id = text(page.get("id"), "");
                String jeton = text(page.get("access_token"), "");
                // Sans jeton, la personne voit la page mais ne peut pas la lire.
                if (id.isEmpty() || jeton.isEmpty()) continue;
                List<Object> taches = arr(page.get("tasks"));
                pages.add(new PageAccordee(id, text(page.get("name"), id), jeton,
                        taches.isEmpty() || taches.contains(TACHE_ANALYSE)));
            }
            String suite = text(obj(reponse.get("paging")).get("next"), null);
            if (suite == null || n == PAGES_DE_RESULTATS_MAX) return pages;
            reponse = graphApi.appelerSuite(suite);
        }
    }

    private List<String> droitsRefuses(String personne) {
        Set<String> accordes = new LinkedHashSet<>();
        for (Object o : arr(graphApi.appeler("/me/permissions", Map.of("access_token", personne)).get("data"))) {
            Map<String, Object> droit = obj(o);
            if ("granted".equals(droit.get("status"))) accordes.add(text(droit.get("permission"), ""));
        }
        return PERMISSIONS.stream().filter(p -> !accordes.contains(p)).toList();
    }

    private static String jetonDe(Map<String, Object> reponse) {
        String jeton = text(reponse.get("access_token"), "");
        if (jeton.isEmpty()) throw new RefusMeta("SANS_JETON", false);
        return jeton;
    }

    /** Meta écrit 0 quand il n'y a pas d'échéance. */
    private static OffsetDateTime date(Object secondes) {
        return secondes instanceof Double d && d > 0
                ? Instant.ofEpochSecond(d.longValue()).atOffset(ZoneOffset.UTC) : null;
    }

    private static String encoder(String valeur) {
        return URLEncoder.encode(valeur, StandardCharsets.UTF_8);
    }
}
