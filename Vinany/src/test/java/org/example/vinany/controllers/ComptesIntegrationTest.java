package org.example.vinany.controllers;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.vinany.services.interfaces.CompteService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Nécessite une base dédiée, créée avec create.sql puis les migrations 01 et 02 : DB_TEST_URL=jdbc:postgresql://… */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("integration")
@EnabledIfEnvironmentVariable(named = "DB_TEST_URL", matches = ".*test.*",
        disabledReason = "DB_TEST_URL doit désigner une base dont le nom contient « test »")
class ComptesIntegrationTest {

    private static final String MDP = "phrase-de-passe-1";
    private static final String COLONNES = "/api/config/columns/donneesFacebookBrute/list";

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired JdbcTemplate sql;
    @Autowired CompteService comptes;
    @Value("${app.config.column-visibility.file}") String fichierColonnes;

    private String alice;
    private String bruno;

    @BeforeEach
    void nommer() {
        String suffixe = UUID.randomUUID().toString().substring(0, 8);
        alice = "it-alice-" + suffixe;
        bruno = "it-bruno-" + suffixe;
    }

    @AfterEach
    void nettoyer() {
        sql.update("DELETE FROM preference_colonnes WHERE utilisateur_id IN (SELECT id FROM utilisateur WHERE identifiant LIKE 'it-%')");
        sql.update("DELETE FROM rattachement_page WHERE utilisateur_id IN (SELECT id FROM utilisateur WHERE identifiant LIKE 'it-%')");
        sql.update("DELETE FROM utilisateur WHERE identifiant LIKE 'it-%'");
    }

    /** Navigateur simulé : garde sa session et demande un jeton CSRF avant chaque écriture. */
    private class Navigateur {
        MockHttpSession session = new MockHttpSession();

        ResultActions lire(String url) throws Exception {
            return garder(mvc.perform(get(url).session(session)));
        }

        ResultActions ecrire(HttpMethod methode, String url, Object corps) throws Exception {
            JsonNode csrf = json.readTree(lire("/auth/csrf").andReturn().getResponse().getContentAsString());
            MockHttpServletRequestBuilder r = request(methode, url).session(session)
                    .header(csrf.get("enTete").asText(), csrf.get("jeton").asText());
            if (corps != null) r.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(corps));
            return garder(mvc.perform(r));
        }

        ResultActions inscrire(String identifiant) throws Exception {
            return ecrire(HttpMethod.POST, "/auth/inscription", Map.of("identifiant", identifiant, "motDePasse", MDP));
        }

        ResultActions connecter(String identifiant, String motDePasse) throws Exception {
            return ecrire(HttpMethod.POST, "/auth/connexion", Map.of("identifiant", identifiant, "motDePasse", motDePasse));
        }

        private ResultActions garder(ResultActions r) {
            MockHttpSession suivante = (MockHttpSession) r.andReturn().getRequest().getSession(false);
            session = suivante == null || suivante.isInvalid() ? new MockHttpSession() : suivante;
            return r;
        }
    }

    private void rattacherUnePage(String identifiant) {
        sql.update("INSERT INTO rattachement_page (utilisateur_id, fb_page_id, type_code) "
                + "SELECT id, '1', 'NON_ENREGISTREE' FROM utilisateur WHERE identifiant = ?", identifiant);
    }

    @ParameterizedTest
    @CsvSource({
            "GET,/", "GET,/swagger-ui/index.html", "GET,/v3/api-docs", "GET,/auth/moi",
            "GET,/collecte/progression", "GET,/collecte/test-connexion", "GET,/configuration/facebook",
            "GET,/entrainement/dernier-resultat", "GET,/recommandation/classes",
            "GET,/donneesfacebookbrutes", "GET,/donneesfacebookencodeds", "GET,/modelesclassificationfacebooks",
            "GET,/modelesclassificationfacebooks/1", "GET,/api/config/columns/donneesFacebookBrute/list",
            "GET,/adresse-inconnue",
            "POST,/collecte/lancer", "POST,/collecte/lancer-async", "POST,/collecte/reinitialiser",
            "PUT,/configuration/facebook", "POST,/entrainement/lancer", "POST,/simulation/predire",
            "POST,/simulation/simuler", "POST,/recommandation", "POST,/recommandation/recommander",
            "POST,/recommandation/suggerer", "POST,/donneesfacebookbrutes/export/csv",
            "POST,/donneesfacebookencodeds/export/csv", "POST,/modelesclassificationfacebooks/export/csv",
            "POST,/modelesclassificationfacebooks", "DELETE,/donneesfacebookbrutes/1", "POST,/auth/deconnexion",
            "POST,/auth/mot-de-passe", "DELETE,/auth/moi"
    })
    void refuseTouteRouteSansSession(String methode, String url) throws Exception {
        Navigateur visiteur = new Navigateur();
        ResultActions r = "GET".equals(methode) ? visiteur.lire(url)
                : visiteur.ecrire(HttpMethod.valueOf(methode), url, Map.of());
        r.andExpect(status().isUnauthorized()).andExpect(jsonPath("$.errors.code").value("SESSION_REQUISE"));
    }

    @Test
    void inscritConnecteEtDeconnecte() throws Exception {
        Navigateur n = new Navigateur();
        MvcResult r = n.inscrire("  " + alice.toUpperCase() + " ").andExpect(status().isCreated())
                .andExpect(jsonPath("$.identifiant").value(alice))
                .andExpect(jsonPath("$.motDePasseAChanger").value(false))
                .andExpect(jsonPath("$.accesDonnees").value(false)).andReturn();
        assertThat(r.getResponse().getContentAsString()).doesNotContain(MDP).doesNotContain("argon2");
        assertThat(sql.queryForObject("SELECT empreinte_mot_de_passe FROM utilisateur WHERE identifiant = ?",
                String.class, alice)).startsWith("$argon2id$");
        n.lire("/auth/moi").andExpect(status().isOk());

        MockHttpSession ouverte = n.session;
        n.ecrire(HttpMethod.POST, "/auth/deconnexion", null).andExpect(status().isNoContent());
        assertThat(ouverte.isInvalid()).isTrue();
        n.lire("/auth/moi").andExpect(status().isUnauthorized());

        String avant = n.session.getId();
        n.connecter(alice, MDP).andExpect(status().isOk());
        assertThat(n.session.getId()).isNotEqualTo(avant);
        n.lire("/auth/moi").andExpect(status().isOk());
    }

    @Test
    void refuseUnDoublonEtDesChampsNonConformes() throws Exception {
        new Navigateur().inscrire(alice).andExpect(status().isCreated());
        new Navigateur().inscrire(alice).andExpect(status().isConflict())
                .andExpect(jsonPath("$.errors.code").value("IDENTIFIANT_DEJA_UTILISE"));
        MvcResult r = new Navigateur().ecrire(HttpMethod.POST, "/auth/inscription",
                        Map.of("identifiant", "a b", "motDePasse", "trop-court"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.identifiant").exists())
                .andExpect(jsonPath("$.errors.motDePasse").exists()).andReturn();
        assertThat(r.getResponse().getContentAsString()).doesNotContain("trop-court");
    }

    @Test
    void donneLaMemeReponsePourUnCompteInconnuEtUnMauvaisMotDePasse() throws Exception {
        new Navigateur().inscrire(alice);
        for (String identifiant : new String[]{alice, bruno}) {
            new Navigateur().connecter(identifiant, "mauvais-mot-de-passe").andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.errors.code").value("IDENTIFIANTS_INVALIDES"))
                    .andExpect(jsonPath("$.message").value("Identifiant ou mot de passe incorrect."));
        }
    }

    @Test
    void temporiseApresCinqEchecs() throws Exception {
        new Navigateur().inscrire(alice);
        for (int i = 0; i < 5; i++) new Navigateur().connecter(alice, "mauvais").andExpect(status().isUnauthorized());
        new Navigateur().connecter(alice, MDP).andExpect(status().isTooManyRequests());
    }

    @Test
    void exigeLeJetonCsrf() throws Exception {
        mvc.perform(post("/auth/inscription").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("identifiant", alice, "motDePasse", MDP))))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.errors.code").value("CSRF_INVALIDE"));
        Navigateur n = new Navigateur();
        JsonNode ancien = json.readTree(n.lire("/auth/csrf").andReturn().getResponse().getContentAsString());
        n.inscrire(alice);
        mvc.perform(post("/auth/deconnexion").session(n.session)
                        .header(ancien.get("enTete").asText(), ancien.get("jeton").asText()))
                .andExpect(status().isForbidden());
    }

    @Test
    void changeLeMotDePasseEtFermeLesAutresSessions() throws Exception {
        Navigateur poste = new Navigateur();
        poste.inscrire(alice);
        Navigateur autre = new Navigateur();
        autre.connecter(alice, MDP).andExpect(status().isOk());

        poste.ecrire(HttpMethod.POST, "/auth/mot-de-passe",
                        Map.of("ancienMotDePasse", "faux", "nouveauMotDePasse", "phrase-de-passe-2"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.errors.code").value("MOT_DE_PASSE_INCORRECT"));
        autre.lire("/auth/moi").andExpect(status().isOk());

        poste.ecrire(HttpMethod.POST, "/auth/mot-de-passe",
                Map.of("ancienMotDePasse", MDP, "nouveauMotDePasse", "phrase-de-passe-2")).andExpect(status().isOk());
        poste.lire("/auth/moi").andExpect(status().isOk());
        autre.lire("/auth/moi").andExpect(status().isUnauthorized());
        new Navigateur().connecter(alice, MDP).andExpect(status().isUnauthorized());
        new Navigateur().connecter(alice, "phrase-de-passe-2").andExpect(status().isOk());
    }

    @Test
    void imposeLeRemplacementApresReinitialisation() throws Exception {
        Navigateur ouvert = new Navigateur();
        ouvert.inscrire(alice);
        rattacherUnePage(alice);
        String provisoire = comptes.reinitialiserMotDePasse(alice);
        ouvert.lire("/auth/moi").andExpect(status().isUnauthorized());

        Navigateur n = new Navigateur();
        n.connecter(alice, provisoire).andExpect(status().isOk())
                .andExpect(jsonPath("$.motDePasseAChanger").value(true))
                .andExpect(jsonPath("$.accesDonnees").value(false));
        for (String url : new String[]{"/collecte/progression", COLONNES, "/v3/api-docs"}) {
            n.lire(url).andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.errors.code").value("MOT_DE_PASSE_A_CHANGER"));
        }
        n.ecrire(HttpMethod.POST, "/auth/mot-de-passe",
                        Map.of("ancienMotDePasse", provisoire, "nouveauMotDePasse", "phrase-de-passe-2"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.accesDonnees").value(true));
        n.lire("/collecte/progression").andExpect(status().isOk());
    }

    @Test
    void activeUnCompteReprisSansMotDePasse() throws Exception {
        sql.update("INSERT INTO utilisateur (identifiant, statut_code, mot_de_passe_a_changer) VALUES (?, 'DESACTIVE', TRUE)", alice);
        new Navigateur().connecter(alice, MDP).andExpect(status().isUnauthorized());
        new Navigateur().connecter(alice, comptes.reinitialiserMotDePasse(alice)).andExpect(status().isOk());
        // Un compte désactivé volontairement le reste.
        sql.update("UPDATE utilisateur SET statut_code = 'DESACTIVE' WHERE identifiant = ?", alice);
        new Navigateur().connecter(alice, comptes.reinitialiserMotDePasse(alice)).andExpect(status().isUnauthorized());
    }

    @Test
    void reserveLesDonneesAuCompteQuiPossedeUnePage() throws Exception {
        Navigateur a = new Navigateur();
        a.inscrire(alice);
        rattacherUnePage(alice);
        Navigateur b = new Navigateur();
        b.inscrire(bruno);
        for (String url : new String[]{"/donneesfacebookbrutes", "/modelesclassificationfacebooks",
                "/configuration/facebook", "/collecte/progression", "/entrainement/dernier-resultat"}) {
            // Une base vide répond 404 sur certaines routes : seul le refus d'accès compte ici.
            assertThat(a.lire(url).andReturn().getResponse().getStatus()).as(url).isIn(200, 204, 404);
            b.lire(url).andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.errors.code").value("DONNEES_INDISPONIBLES"));
        }
        b.ecrire(HttpMethod.POST, "/entrainement/lancer", null).andExpect(status().isForbidden());
        b.lire("/v3/api-docs").andExpect(status().isOk());
    }

    @Test
    void regleLesColonnesParCompte() throws Exception {
        byte[] fichier = Files.readAllBytes(Path.of(fichierColonnes));
        Navigateur a = new Navigateur();
        a.inscrire(alice);
        Navigateur b = new Navigateur();
        b.inscrire(bruno);
        String parDefaut = json.readTree(b.lire(COLONNES).andReturn().getResponse().getContentAsString()).get("data").toString();
        assertThat(parDefaut).contains("longueurMessage");

        a.ecrire(HttpMethod.PUT, COLONNES, new String[]{"id", "vues"}).andExpect(status().isOk());
        a.ecrire(HttpMethod.PUT, COLONNES, new String[]{"id", "reactions"}).andExpect(status().isOk());
        a.lire(COLONNES).andExpect(jsonPath("$.data.length()").value(2)).andExpect(jsonPath("$.data[1]").value("reactions"));
        assertThat(json.readTree(b.lire(COLONNES).andReturn().getResponse().getContentAsString()).get("data").toString())
                .isEqualTo(parDefaut);

        a.ecrire(HttpMethod.PUT, COLONNES, new String[]{"inconnue"}).andExpect(status().isBadRequest());
        a.ecrire(HttpMethod.PUT, "/api/config/columns/modelesClassificationFacebook/list", new String[]{"modeleBinaire"})
                .andExpect(status().isBadRequest());
        a.lire("/api/config/columns/autre/list").andExpect(status().isNotFound());
        a.lire("/api/config/columns/modelesClassificationFacebook/detail")
                .andExpect(jsonPath("$.data[?(@ == 'modeleBinaire')]").isEmpty());

        a.ecrire(HttpMethod.DELETE, COLONNES, null).andExpect(status().isOk());
        assertThat(json.readTree(a.lire(COLONNES).andReturn().getResponse().getContentAsString()).get("data").toString())
                .isEqualTo(parDefaut);
        assertThat(Files.readAllBytes(Path.of(fichierColonnes))).isEqualTo(fichier);
    }

    @Test
    void supprimeUnCompteSansPage() throws Exception {
        Navigateur a = new Navigateur();
        a.inscrire(alice);
        a.ecrire(HttpMethod.PUT, COLONNES, new String[]{"id"});
        a.ecrire(HttpMethod.DELETE, "/auth/moi", Map.of("motDePasse", "faux")).andExpect(status().isUnprocessableEntity());
        rattacherUnePage(alice);
        a.ecrire(HttpMethod.DELETE, "/auth/moi", Map.of("motDePasse", MDP)).andExpect(status().isConflict());
        sql.update("DELETE FROM rattachement_page WHERE utilisateur_id = (SELECT id FROM utilisateur WHERE identifiant = ?)", alice);
        a.ecrire(HttpMethod.DELETE, "/auth/moi", Map.of("motDePasse", MDP)).andExpect(status().isNoContent());
        a.lire("/auth/moi").andExpect(status().isUnauthorized());
        assertThat(sql.queryForObject("SELECT count(*) FROM utilisateur WHERE identifiant = ?", Integer.class, alice)).isZero();
    }
}
