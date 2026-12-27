package org.example.vinany.controllers;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.HttpMethod;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.example.vinany.controllers.MetaSimulee.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Parcours de consentement avec Meta simulé. Même base dédiée que PagesIntegrationTest. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("integration")
@ExtendWith(OutputCaptureExtension.class)
@EnabledIfEnvironmentVariable(named = "DB_TEST_URL", matches = ".*test.*",
        disabledReason = "DB_TEST_URL doit désigner une base dont le nom contient « test »")
class FacebookIntegrationTest {

    private static final String PAGE = "990000000011";
    private static final String AUTRE_PAGE = "990000000012";
    private static final String[] DROITS =
            {"pages_show_list", "pages_read_engagement", "pages_read_user_content", "read_insights"};

    private static HttpServer meta;

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired JdbcTemplate sql;

    private Navigateur alice;
    private Navigateur bruno;

    @DynamicPropertySource
    static void configurer(DynamicPropertyRegistry r) throws Exception {
        meta = MetaSimulee.demarrer();
        String serveur = "http://127.0.0.1:" + meta.getAddress().getPort();
        r.add("app.meta.graph-url", () -> serveur);
        r.add("app.meta.dialog-url", () -> serveur);
        r.add("app.meta.app-id", () -> APPLICATION);
        r.add("app.meta.app-secret", () -> CLE_APPLICATION);
        r.add("app.meta.redirect-uri", () -> "http://localhost:5173/vinany/facebook/retour");
        r.add("app.jetons.cle-active", () -> "t");
        r.add("app.jetons.cles", () -> "t:" + Base64.getEncoder().encodeToString(new byte[32]));
    }

    @AfterAll
    static void arreter() {
        if (meta != null) meta.stop(0);
    }

    @BeforeEach
    void inscrire() throws Exception {
        nettoyer();
        String suffixe = UUID.randomUUID().toString().substring(0, 8);
        alice = new Navigateur(mvc, json);
        alice.inscrire("it-alice-" + suffixe).andExpect(status().isCreated());
        bruno = new Navigateur(mvc, json);
        bruno.inscrire("it-bruno-" + suffixe).andExpect(status().isCreated());
        for (String page : List.of(PAGE, AUTRE_PAGE)) {
            DIAGNOSTICS.put(jeton(page, "fb"), diagnostic(APPLICATION, page, DROITS));
        }
    }

    @AfterEach
    void nettoyer() {
        MetaSimulee.oublier();
        String pages = "(SELECT r.id FROM rattachement_page r JOIN utilisateur u ON u.id = r.utilisateur_id "
                + "WHERE u.identifiant LIKE 'it-%')";
        for (String table : List.of("acces_permission", "acces_facebook", "execution")) {
            sql.update("DELETE FROM " + table + " WHERE rattachement_id IN " + pages);
        }
        sql.update("DELETE FROM rattachement_page WHERE id IN " + pages);
        sql.update("DELETE FROM utilisateur WHERE identifiant LIKE 'it-%'");
    }

    private JsonNode corps(ResultActions r) throws Exception {
        return json.readTree(r.andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8));
    }

    /** Ouvre un consentement et renvoie la valeur state transmise à Meta. */
    private String demander(Navigateur n, String aReconnecter) throws Exception {
        Map<String, String> demande = aReconnecter == null ? Map.of() : Map.of("aReconnecter", aReconnecter);
        String url = corps(n.ecrire(HttpMethod.POST, "/facebook/autorisation", demande).andExpect(status().isOk()))
                .get("url").asText();
        return UriComponentsBuilder.fromUriString(url).build().getQueryParams().getFirst("state");
    }

    private String retour(Navigateur n, String parametres) throws Exception {
        return n.lire("/facebook/retour?" + parametres).andExpect(status().isFound())
                .andReturn().getResponse().getHeader("Location");
    }

    /** Parcours complet jusqu'au choix. Renvoie la référence de l'autorisation. */
    private String autoriser(Navigateur n, String aReconnecter, String... pages) throws Exception {
        String code = "code-" + UUID.randomUUID();
        CODES.put(code, List.of(pages));
        String ecran = retour(n, "code=" + code + "&state=" + demander(n, aReconnecter));
        assertThat(ecran).startsWith("/pages/facebook/").doesNotContain("code").doesNotContain("?");
        return ecran.substring("/pages/facebook/".length());
    }

    private JsonNode confirmer(Navigateur n, String ref, String... pages) throws Exception {
        return corps(n.ecrire(HttpMethod.POST, "/facebook/choix/" + ref + "/confirmer", Map.of("pages", pages))
                .andExpect(status().isOk()));
    }

    private String ajouter(Navigateur n, String page, String jeton) throws Exception {
        return corps(n.ecrire(HttpMethod.POST, "/pages", Map.of("pageId", page, "accessToken", jeton))
                .andExpect(status().isCreated())).get("id").asText();
    }

    private byte[] chiffre(String id) {
        return sql.queryForObject("SELECT jeton_chiffre FROM acces_facebook WHERE rattachement_id = ?::uuid", byte[].class, id);
    }

    @Test
    void ajouteLesPagesChoisiesSansMontrerDeSecret(CapturedOutput journal) throws Exception {
        alice.lire("/facebook/disponibilite").andExpect(jsonPath("$.disponible").value(true));
        String url = corps(alice.ecrire(HttpMethod.POST, "/facebook/autorisation", Map.of())).get("url").asText();
        assertThat(URLDecoder.decode(url, StandardCharsets.UTF_8)).contains("/v27.0/dialog/oauth?client_id=" + APPLICATION)
                .contains("redirect_uri=http://localhost:5173/vinany/facebook/retour").contains("response_type=code")
                .contains("scope=" + String.join(",", DROITS)).doesNotContain(CLE_APPLICATION);

        String ref = autoriser(alice, null, PAGE, AUTRE_PAGE);
        ResultActions lecture = alice.lire("/facebook/choix/" + ref).andExpect(status().isOk());
        String proposees = lecture.andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        JsonNode choix = json.readTree(proposees);
        assertThat(choix.get("pages")).hasSize(2);
        assertThat(choix.get("pages").get(0).get("typeCode").isNull()).isTrue();
        assertThat(choix.get("permissions")).allMatch(p -> p.get("accordee").asBoolean());

        JsonNode bilan = confirmer(alice, ref, AUTRE_PAGE);
        assertThat(bilan).hasSize(1);
        String id = bilan.get(0).get("pageId").asText();
        alice.lire("/pages").andExpect(jsonPath("$.length()").value(1));
        String fiche = alice.lire("/pages/" + id).andExpect(jsonPath("$.typeCode").value("ENREGISTREE"))
                .andExpect(jsonPath("$.acces.etatCode").value("VALIDE"))
                .andExpect(jsonPath("$.acces.application").value(APPLICATION))
                .andExpect(jsonPath("$.acces.dateExpiration").isEmpty())
                .andExpect(jsonPath("$.acces.dateFinDonnees").isNotEmpty())
                .andExpect(jsonPath("$.acces.permissions.length()").value(4))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertThat(new String(chiffre(id), StandardCharsets.ISO_8859_1)).doesNotContain("secret");

        // La référence a servi : une seconde confirmation ne crée rien.
        alice.ecrire(HttpMethod.POST, "/facebook/choix/" + ref + "/confirmer", Map.of("pages", List.of(PAGE)))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.errors.code").value("AUTORISATION_INTROUVABLE"));
        for (String texte : List.of(proposees, bilan.toString(), fiche, journal.getAll())) {
            assertThat(texte).doesNotContain("secret-").doesNotContain("personne-").doesNotContain("code-")
                    .doesNotContain(CLE_APPLICATION);
        }
    }

    @Test
    void refuseUnRetourInconnuRejoueOuDUneAutreSession() throws Exception {
        String etat = demander(alice, null);
        CODES.put("bon", List.of(PAGE));
        String attendu = "/pages?facebook=expiree";
        assertThat(retour(new Navigateur(mvc, json), "code=bon&state=" + etat)).isEqualTo(attendu);
        assertThat(retour(bruno, "code=bon&state=" + etat)).isEqualTo(attendu);
        assertThat(retour(alice, "code=bon&state=invente")).isEqualTo(attendu);
        assertThat(retour(alice, "code=bon")).isEqualTo(attendu);
        assertThat(CHEMINS).isEmpty();

        assertThat(retour(alice, "code=bon&state=" + etat)).startsWith("/pages/facebook/");
        CODES.put("bon", List.of(PAGE));
        assertThat(retour(alice, "code=bon&state=" + etat)).isEqualTo(attendu);

        // Deux onglets : chaque demande garde sa propre valeur.
        String premier = demander(alice, null);
        String second = demander(alice, null);
        assertThat(retour(alice, "code=bon&state=" + second)).startsWith("/pages/facebook/");
        CODES.put("bon", List.of(PAGE));
        assertThat(retour(alice, "code=bon&state=" + premier)).startsWith("/pages/facebook/");

        // La déconnexion abandonne les autorisations en cours.
        String abandonnee = demander(alice, null);
        alice.ecrire(HttpMethod.POST, "/auth/deconnexion", null);
        CODES.put("bon", List.of(PAGE));
        assertThat(retour(alice, "code=bon&state=" + abandonnee)).isEqualTo(attendu);
    }

    @Test
    void expliqueUnConsentementSansSuite() throws Exception {
        assertThat(retour(alice, "error=access_denied&error_reason=user_denied&state=" + demander(alice, null)))
                .isEqualTo("/pages?facebook=refusee");
        assertThat(retour(alice, "error=server_error&state=" + demander(alice, null))).isEqualTo("/pages?facebook=echec");
        assertThat(retour(alice, "code=inconnu&state=" + demander(alice, null))).isEqualTo("/pages?facebook=echec");
        CODES.put("vide", List.of());
        assertThat(retour(alice, "code=vide&state=" + demander(alice, null))).isEqualTo("/pages?facebook=sans-page");
        alice.lire("/pages").andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void reconnecteSeulementLaPageDemandee() throws Exception {
        String id = ajouter(alice, PAGE, jeton(PAGE, "ancien"));
        byte[] ancien = chiffre(id);
        bruno.ecrire(HttpMethod.POST, "/facebook/autorisation", Map.of("aReconnecter", id)).andExpect(status().isNotFound());

        CODES.put("autre", List.of(AUTRE_PAGE));
        assertThat(retour(alice, "code=autre&state=" + demander(alice, id))).isEqualTo("/pages/" + id + "?facebook=autre-page");

        // Droit manquant : l'ancien jeton reste en place.
        DIAGNOSTICS.put(jeton(PAGE, "fb"), diagnostic(APPLICATION, PAGE, "pages_show_list", "pages_read_engagement", "pages_read_user_content"));
        JsonNode refus = confirmer(alice, autoriser(alice, id, PAGE, AUTRE_PAGE), PAGE).get(0);
        assertThat(refus.get("code").asText()).isEqualTo("JETON_SANS_DROIT");
        assertThat(refus.get("message").asText()).contains("lecture des statistiques");
        // Jeton d'une autre application : refusé aussi.
        DIAGNOSTICS.put(jeton(PAGE, "fb"), diagnostic("222", PAGE, DROITS));
        assertThat(confirmer(alice, autoriser(alice, id, PAGE), PAGE).get(0).get("code").asText()).isEqualTo("JETON_REFUSE");
        assertThat(chiffre(id)).isEqualTo(ancien);

        DIAGNOSTICS.put(jeton(PAGE, "fb"), diagnostic(APPLICATION, PAGE, DROITS));
        String ref = autoriser(alice, id, AUTRE_PAGE, PAGE);
        alice.lire("/facebook/choix/" + ref).andExpect(jsonPath("$.pages.length()").value(1))
                .andExpect(jsonPath("$.aReconnecter").value(id));
        alice.ecrire(HttpMethod.POST, "/facebook/choix/" + ref + "/confirmer", Map.of("pages", List.of(AUTRE_PAGE)))
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.errors.code").value("PAGE_NON_PROPOSEE"));
        assertThat(confirmer(alice, ref, PAGE).get(0).get("pageId").asText()).isEqualTo(id);
        assertThat(chiffre(id)).isNotEqualTo(ancien);
        alice.lire("/pages").andExpect(jsonPath("$.length()").value(1));

        // Page supprimée pendant le consentement : une reconnexion ne la recrée pas.
        ref = autoriser(alice, id, PAGE);
        alice.ecrire(HttpMethod.DELETE, "/pages/" + id, null).andExpect(status().isNoContent());
        assertThat(confirmer(alice, ref, PAGE).get(0).get("code").asText()).isEqualTo("PAGE_INTROUVABLE");
        alice.lire("/pages").andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void separeLesComptesEtReprendApresUnePanne() throws Exception {
        String id = ajouter(alice, PAGE, jeton(PAGE, "ancien"));
        alice.ecrire(HttpMethod.DELETE, "/pages/" + id + "/acces", null).andExpect(status().isOk());

        String ref = autoriser(alice, null, PAGE, AUTRE_PAGE);
        bruno.lire("/facebook/choix/" + ref).andExpect(status().isNotFound());
        bruno.ecrire(HttpMethod.POST, "/facebook/choix/" + ref + "/confirmer", Map.of("pages", List.of(PAGE)))
                .andExpect(status().isNotFound());
        alice.lire("/facebook/choix/" + ref).andExpect(jsonPath("$.pages[0].typeCode").value("NON_ENREGISTREE"));
        alice.ecrire(HttpMethod.POST, "/facebook/choix/" + ref + "/confirmer", Map.of("pages", List.of()))
                .andExpect(status().isBadRequest());

        diagnosticEnPanne = true;
        assertThat(confirmer(alice, ref, PAGE).get(0).get("code").asText()).isEqualTo("META_INDISPONIBLE");
        diagnosticEnPanne = false;
        // Même référence après la panne. La page connue garde son identifiant, donc son historique.
        JsonNode bilan = confirmer(alice, ref, PAGE, AUTRE_PAGE, PAGE);
        assertThat(bilan).hasSize(2);
        assertThat(bilan.get(0).get("pageId").asText()).isEqualTo(id);
        bruno.lire("/pages").andExpect(jsonPath("$.length()").value(0));

        ref = autoriser(alice, null, PAGE);
        alice.ecrire(HttpMethod.DELETE, "/facebook/choix/" + ref, null).andExpect(status().isNoContent());
        alice.lire("/facebook/choix/" + ref).andExpect(status().isNotFound());
    }

    @Test
    void diagnostiqueAussiUnJetonSaisi() throws Exception {
        String saisi = jeton(PAGE, "saisi");
        String id = ajouter(alice, PAGE, saisi);
        String controle = "/pages/" + id + "/verifier";
        alice.lire("/pages/" + id).andExpect(jsonPath("$.acces.etatCode").value("PARTIEL"))
                .andExpect(jsonPath("$.acces.application").isEmpty()).andExpect(jsonPath("$.acces.permissions.length()").value(0));

        DIAGNOSTICS.put(saisi, diagnostic("222", PAGE, DROITS));
        alice.ecrire(HttpMethod.POST, controle, null).andExpect(jsonPath("$.acces.etatCode").value("VALIDE"))
                .andExpect(jsonPath("$.acces.application").value("222"));

        // Une panne garde l'état précédent.
        diagnosticEnPanne = true;
        alice.ecrire(HttpMethod.POST, controle, null).andExpect(status().isServiceUnavailable());
        diagnosticEnPanne = false;
        alice.lire("/pages/" + id).andExpect(jsonPath("$.acces.etatCode").value("VALIDE"));

        // Droits accordés pour une autre page seulement.
        DIAGNOSTICS.put(saisi, diagnostic("222", AUTRE_PAGE, DROITS));
        alice.ecrire(HttpMethod.POST, controle, null).andExpect(jsonPath("$.acces.etatCode").value("DROIT_MANQUANT"))
                .andExpect(jsonPath("$.acces.permissions[3].accordee").value(false));

        // Oublier le jeton efface aussi le diagnostic.
        alice.ecrire(HttpMethod.DELETE, "/pages/" + id + "/acces", null).andExpect(jsonPath("$.acces").isEmpty());
    }
}
