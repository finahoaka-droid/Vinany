package org.example.vinany.controllers;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import org.example.vinany.exception.CompteException;
import org.example.vinany.services.ChiffrementJetons;
import org.example.vinany.services.interfaces.PageService;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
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

import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.*;
import java.util.concurrent.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Meta est remplacé par un serveur local. Même base dédiée que ComptesIntegrationTest. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("integration")
@ExtendWith(OutputCaptureExtension.class)
@EnabledIfEnvironmentVariable(named = "DB_TEST_URL", matches = ".*test.*",
        disabledReason = "DB_TEST_URL doit désigner une base dont le nom contient « test »")
class PagesIntegrationTest {

    /** Le jeton simulé contient l'identifiant de sa page : secret-page-suffixe. */
    private static final String PAGE = "990000000001";
    private static final String AUTRE_PAGE = "990000000002";
    private static final String JETON = "secret-" + PAGE + "-a";
    private static final String CLES = "neuve:" + cle(1) + ",ancienne:" + cle(2);

    private static final Map<String, int[]> REFUS = new ConcurrentHashMap<>();
    private static final Set<String> JETONS_RECUS = ConcurrentHashMap.newKeySet();
    private static HttpServer meta;

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired JdbcTemplate sql;
    @Autowired PageService pages;

    private Navigateur alice;
    private Navigateur bruno;
    private String nomAlice;

    private static String cle(int octet) {
        byte[] b = new byte[32];
        b[0] = (byte) octet;
        return Base64.getEncoder().encodeToString(b);
    }

    @DynamicPropertySource
    static void configurer(DynamicPropertyRegistry r) throws Exception {
        meta = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        meta.setExecutor(Executors.newCachedThreadPool(t -> {
            Thread fil = new Thread(t);
            fil.setDaemon(true);
            return fil;
        }));
        meta.createContext("/", echange -> {
            String jeton = Arrays.stream(echange.getRequestURI().getRawQuery().split("&"))
                    .filter(p -> p.startsWith("access_token=")).findFirst().orElseThrow().substring(13);
            byte[] corps = repondre(echange.getRequestURI().getPath(),
                    URLDecoder.decode(jeton, StandardCharsets.UTF_8)).getBytes(StandardCharsets.UTF_8);
            echange.sendResponseHeaders(200, corps.length);
            echange.getResponseBody().write(corps);
            echange.close();
        });
        meta.start();
        String sorties = Files.createTempDirectory("vinany-it").toString();
        r.add("app.meta.graph-url", () -> "http://127.0.0.1:" + meta.getAddress().getPort());
        r.add("app.jetons.cle-active", () -> "neuve");
        r.add("app.jetons.cles", () -> CLES);
        r.add("app.collecte.csv-output-dir", () -> sorties);
    }

    private static String repondre(String chemin, String jeton) {
        JETONS_RECUS.add(jeton);
        int[] refus = REFUS.get(jeton);
        if (refus != null) {
            return "{\"error\":{\"message\":\"Refus de " + jeton + "\",\"code\":" + refus[0]
                    + ",\"error_subcode\":" + refus[1] + "}}";
        }
        String page = jeton.split("-")[1];
        if (chemin.equals("/v27.0/me")) return "{\"id\":\"" + page + "\",\"name\":\"Page " + page + "\"}";
        if (chemin.endsWith("/posts")) {
            return "{\"data\":[{\"id\":\"" + page + "_1\",\"created_time\":\"2026-01-05T08:00:00+0000\",\"message\":\"Bonjour\"}]}";
        }
        if (chemin.endsWith("/insights")) {
            return "{\"data\":[{\"name\":\"post_media_view\",\"values\":[{\"value\":10}]},"
                    + "{\"name\":\"post_reactions_by_type_total\",\"values\":[{\"value\":{\"like\":3}}]}]}";
        }
        return "{\"summary\":{\"total_count\":2}}";
    }

    @AfterAll
    static void arreter() {
        if (meta != null) meta.stop(0);
    }

    @BeforeEach
    void inscrire() throws Exception {
        nettoyer();
        String suffixe = UUID.randomUUID().toString().substring(0, 8);
        nomAlice = "it-alice-" + suffixe;
        alice = new Navigateur(mvc, json);
        alice.inscrire(nomAlice).andExpect(status().isCreated());
        bruno = new Navigateur(mvc, json);
        bruno.inscrire("it-bruno-" + suffixe).andExpect(status().isCreated());
    }

    @AfterEach
    void nettoyer() {
        REFUS.clear();
        JETONS_RECUS.clear();
        String pages = "(SELECT r.id FROM rattachement_page r JOIN utilisateur u ON u.id = r.utilisateur_id "
                + "WHERE u.identifiant LIKE 'it-%')";
        for (String table : List.of("donnees_facebook_encoded", "donnees_facebook_brutes", "acces_facebook", "execution")) {
            sql.update("DELETE FROM " + table + " WHERE rattachement_id IN " + pages);
        }
        sql.update("DELETE FROM configuration_facebook WHERE page_id LIKE '9900000%'");
        sql.update("DELETE FROM rattachement_page WHERE id IN " + pages);
        sql.update("DELETE FROM utilisateur WHERE identifiant LIKE 'it-%'");
    }

    private JsonNode corps(ResultActions r) throws Exception {
        return json.readTree(r.andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8));
    }

    private ResultActions ajouter(Navigateur n, String page, String jeton) throws Exception {
        return n.ecrire(HttpMethod.POST, "/pages", Map.of("pageId", page, "accessToken", jeton));
    }

    private String ajouterEtLireId(Navigateur n, String page, String jeton) throws Exception {
        return corps(ajouter(n, page, jeton).andExpect(status().isCreated())).get("id").asText();
    }

    private ResultActions renouveler(Navigateur n, String id, String jeton) throws Exception {
        return n.ecrire(HttpMethod.PUT, "/pages/" + id + "/acces", Map.of("accessToken", jeton));
    }

    private void marquerReprise(String id) {
        sql.update("INSERT INTO execution (rattachement_id, type_code, etat_code, date_debut, date_fin) "
                + "VALUES (?::uuid, 'REPRISE', 'TERMINE', now(), now())", id);
    }

    private byte[] chiffre(String id) {
        return sql.queryForObject("SELECT jeton_chiffre FROM acces_facebook WHERE rattachement_id = ?::uuid", byte[].class, id);
    }

    @Test
    void deuxComptesRattachentLaMemePageSansSeVoir() throws Exception {
        String chezAlice = ajouterEtLireId(alice, PAGE, JETON);
        String chezBruno = ajouterEtLireId(bruno, PAGE, "secret-" + PAGE + "-b");
        assertThat(chezAlice).isNotEqualTo(chezBruno);
        assertThat(new String(chiffre(chezAlice), StandardCharsets.ISO_8859_1)).doesNotContain("secret");

        String url = "/pages/" + chezAlice;
        for (ResultActions r : List.of(bruno.lire(url),
                bruno.ecrire(HttpMethod.PATCH, url, Map.of("alias", "Prise")),
                bruno.ecrire(HttpMethod.DELETE, url, null),
                bruno.ecrire(HttpMethod.PUT, url + "/active", null),
                renouveler(bruno, chezAlice, JETON),
                bruno.ecrire(HttpMethod.DELETE, url + "/acces", null),
                bruno.ecrire(HttpMethod.POST, url + "/verifier", null),
                bruno.lire("/pages/" + UUID.randomUUID()))) {
            r.andExpect(status().isNotFound()).andExpect(jsonPath("$.errors.code").value("PAGE_INTROUVABLE"));
        }

        bruno.ecrire(HttpMethod.PATCH, "/pages/" + chezBruno, Map.of("alias", " Boutique ")).andExpect(status().isOk())
                .andExpect(jsonPath("$.alias").value("Boutique"));
        bruno.ecrire(HttpMethod.DELETE, "/pages/" + chezBruno + "/acces", null)
                .andExpect(jsonPath("$.typeCode").value("NON_ENREGISTREE")).andExpect(jsonPath("$.acces").isEmpty());
        alice.lire("/pages").andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].alias").isEmpty())
                .andExpect(jsonPath("$[0].nomOfficiel").value("Page " + PAGE))
                .andExpect(jsonPath("$[0].typeCode").value("ENREGISTREE"))
                .andExpect(jsonPath("$[0].acces.etatCode").value("PARTIEL"));
    }

    @ParameterizedTest
    @CsvSource({"190,463,422,JETON_EXPIRE", "190,0,422,JETON_REFUSE", "10,0,422,JETON_SANS_DROIT",
            "200,0,422,JETON_SANS_DROIT", "4,0,503,META_INDISPONIBLE", "100,0,503,META_INDISPONIBLE"})
    void unRefusConserveLAncienJetonSansFuite(int code, int sousCode, int statut, String attendu,
                                              CapturedOutput journal) throws Exception {
        String id = ajouterEtLireId(alice, PAGE, JETON);
        byte[] avant = chiffre(id);
        String nouveau = "secret-" + PAGE + "-nouveau";
        REFUS.put(nouveau, new int[]{code, sousCode});
        for (ResultActions r : List.of(renouveler(alice, id, nouveau), ajouter(bruno, PAGE, nouveau))) {
            r.andExpect(status().is(statut)).andExpect(jsonPath("$.errors.code").value(attendu));
            assertThat(r.andReturn().getResponse().getContentAsString()).doesNotContain("secret-");
        }
        assertThat(chiffre(id)).isEqualTo(avant);
        bruno.lire("/pages").andExpect(jsonPath("$.length()").value(0));
        assertThat(journal.getAll()).doesNotContain("secret-");
    }

    @Test
    void refuseLeJetonDUneAutrePage() throws Exception {
        String id = ajouterEtLireId(alice, PAGE, JETON);
        byte[] avant = chiffre(id);
        renouveler(alice, id, "secret-" + AUTRE_PAGE + "-a").andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.errors.code").value("JETON_AUTRE_PAGE"));
        assertThat(chiffre(id)).isEqualTo(avant);
        renouveler(alice, id, "secret-" + PAGE + "-c").andExpect(status().isOk());
        assertThat(chiffre(id)).isNotEqualTo(avant);
    }

    @Test
    void refuseLesDoublonsMemeSimultanes() throws Exception {
        ExecutorService fils = Executors.newFixedThreadPool(4);
        try {
            List<Future<Integer>> reponses = new ArrayList<>();
            for (int i = 0; i < 4; i++) {
                Navigateur n = new Navigateur(mvc, json);
                n.connecter(nomAlice, Navigateur.MDP).andExpect(status().isOk());
                reponses.add(fils.submit(() -> ajouter(n, PAGE, JETON).andReturn().getResponse().getStatus()));
            }
            List<Integer> statuts = new ArrayList<>();
            for (Future<Integer> f : reponses) statuts.add(f.get(30, TimeUnit.SECONDS));
            assertThat(statuts).containsExactlyInAnyOrder(201, 409, 409, 409);
        } finally {
            fils.shutdownNow();
        }
        ajouter(alice, PAGE, JETON).andExpect(status().isConflict())
                .andExpect(jsonPath("$.errors.code").value("PAGE_DEJA_ENREGISTREE"));
        alice.lire("/pages").andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void refuseUneSaisieNonConformeSansLaRepeter(CapturedOutput journal) throws Exception {
        ResultActions r = ajouter(alice, "secret-id", "secret-" + "x".repeat(5000)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.pageId").exists()).andExpect(jsonPath("$.errors.accessToken").exists());
        assertThat(r.andReturn().getResponse().getContentAsString()).doesNotContain("secret-");
        alice.ecrire(HttpMethod.PUT, "/configuration/facebook", Map.of("pageId", PAGE, "accessToken", JETON))
                .andExpect(status().isForbidden());
        assertThat(journal.getAll()).doesNotContain("secret-");
    }

    @Test
    void oublieReenregistreEtSupprime() throws Exception {
        String id = ajouterEtLireId(alice, PAGE, JETON);
        alice.ecrire(HttpMethod.DELETE, "/pages/" + id + "/acces", null).andExpect(status().isOk());
        assertThat(sql.queryForObject("SELECT count(*) FROM acces_facebook WHERE rattachement_id = ?::uuid", Integer.class, id)).isZero();
        alice.ecrire(HttpMethod.POST, "/pages/" + id + "/verifier", null).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.errors.code").value("JETON_REQUIS"));
        assertThat(ajouterEtLireId(alice, PAGE, JETON)).isEqualTo(id);

        marquerReprise(id);
        alice.ecrire(HttpMethod.DELETE, "/pages/" + id, null).andExpect(status().isConflict())
                .andExpect(jsonPath("$.errors.code").value("PAGE_AVEC_DONNEES"));
        alice.ecrire(HttpMethod.DELETE, "/auth/moi", Map.of("motDePasse", Navigateur.MDP)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.errors.code").value("COMPTE_AVEC_DONNEES"));
        sql.update("DELETE FROM execution WHERE rattachement_id = ?::uuid", id);
        alice.ecrire(HttpMethod.DELETE, "/pages/" + id, null).andExpect(status().isNoContent());
        alice.lire("/pages").andExpect(jsonPath("$.length()").value(0));

        ajouterEtLireId(alice, PAGE, JETON);
        alice.ecrire(HttpMethod.DELETE, "/auth/moi", Map.of("motDePasse", Navigateur.MDP)).andExpect(status().isNoContent());
        assertThat(sql.queryForObject("SELECT count(*) FROM utilisateur WHERE identifiant = ?", Integer.class, nomAlice)).isZero();
    }

    @Test
    void noteLeResultatDuControle() throws Exception {
        String id = ajouterEtLireId(alice, PAGE, JETON);
        String url = "/pages/" + id + "/verifier";
        REFUS.put(JETON, new int[]{190, 463});
        alice.ecrire(HttpMethod.POST, url, null).andExpect(status().isOk()).andExpect(jsonPath("$.acces.etatCode").value("EXPIRE"));
        REFUS.put(JETON, new int[]{2, 0});
        alice.ecrire(HttpMethod.POST, url, null).andExpect(status().isServiceUnavailable());
        alice.lire("/pages/" + id).andExpect(jsonPath("$.acces.etatCode").value("EXPIRE"));
        REFUS.put(JETON, new int[]{190, 460});
        alice.ecrire(HttpMethod.POST, url, null).andExpect(jsonPath("$.acces.etatCode").value("REVOQUE"))
                .andExpect(jsonPath("$.acces.etatLibelle").value("Révoqué"));
        REFUS.clear();
        alice.ecrire(HttpMethod.POST, url, null).andExpect(jsonPath("$.acces.etatCode").value("PARTIEL"));
    }

    @Test
    void ouvreLesDonneesALaSeulePageReprise() throws Exception {
        String donnees = "/collecte/progression";
        alice.lire(donnees).andExpect(status().isForbidden()).andExpect(jsonPath("$.errors.code").value("DONNEES_INDISPONIBLES"));
        String reprise = ajouterEtLireId(alice, PAGE, JETON);
        alice.lire(donnees).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errors.code").value("DONNEES_PAGE_INDISPONIBLES"));
        marquerReprise(reprise);
        alice.lire(donnees).andExpect(status().isOk());

        String seconde = ajouterEtLireId(alice, AUTRE_PAGE, "secret-" + AUTRE_PAGE + "-a");
        alice.lire(donnees).andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.errors.code").value("PAGE_REQUISE"));
        alice.page = seconde;
        for (String url : new String[]{donnees, "/donneesfacebookbrutes", "/modelesclassificationfacebooks", "/entrainement/dernier-resultat"}) {
            alice.lire(url).andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.errors.code").value("DONNEES_PAGE_INDISPONIBLES"));
        }
        alice.lire("/configuration/facebook").andExpect(status().isOk()).andExpect(jsonPath("$.pageId").value(AUTRE_PAGE))
                .andExpect(jsonPath("$.tokenApercu").isEmpty());
        alice.lire("/pages/" + reprise).andExpect(status().isConflict()).andExpect(jsonPath("$.errors.code").value("PAGE_INCOHERENTE"));
        alice.page = reprise;
        alice.lire(donnees).andExpect(status().isOk());
        alice.ecrire(HttpMethod.PUT, "/configuration/facebook", null).andExpect(status().isGone());

        // Bruno a sa propre page : il ne peut pas désigner celle d'Alice.
        ajouterEtLireId(bruno, PAGE, "secret-" + PAGE + "-b");
        for (String page : new String[]{reprise, UUID.randomUUID().toString(), "n'importe quoi"}) {
            bruno.page = page;
            bruno.lire(donnees).andExpect(status().isNotFound()).andExpect(jsonPath("$.errors.code").value("PAGE_INTROUVABLE"));
            bruno.ecrire(HttpMethod.POST, "/collecte/lancer", Map.of("since", "2026-01-01", "until", "2026-01-31"))
                    .andExpect(status().isNotFound());
        }
    }

    @Test
    void proposeLaDernierePageUtilisee() throws Exception {
        String premiere = ajouterEtLireId(alice, PAGE, JETON);
        String seconde = ajouterEtLireId(alice, AUTRE_PAGE, "secret-" + AUTRE_PAGE + "-a");
        alice.ecrire(HttpMethod.PUT, "/pages/" + seconde + "/active", null).andExpect(status().isNoContent());
        alice.lire("/pages").andExpect(jsonPath("$[0].id").value(seconde));
        alice.ecrire(HttpMethod.PUT, "/pages/" + premiere + "/active", null).andExpect(status().isNoContent());
        alice.lire("/pages").andExpect(jsonPath("$[0].id").value(premiere));
    }

    @Test
    void collecteAvecLeJetonDeLaPageActive(CapturedOutput journal) throws Exception {
        String id = ajouterEtLireId(alice, PAGE, JETON);
        marquerReprise(id);
        ajouterEtLireId(bruno, PAGE, "secret-" + PAGE + "-b");
        JETONS_RECUS.clear();
        Map<String, String> periode = Map.of("since", "2026-01-01", "until", "2026-01-31");
        ResultActions r = alice.ecrire(HttpMethod.POST, "/collecte/lancer", periode).andExpect(status().isOk())
                .andExpect(jsonPath("$.nbLignesCreees").value(1));
        assertThat(JETONS_RECUS).containsExactly(JETON);
        for (String table : List.of("donnees_facebook_brutes", "donnees_facebook_encoded")) {
            assertThat(sql.queryForObject("SELECT rattachement_id::text FROM " + table + " WHERE fb_post_id = ?",
                    String.class, PAGE + "_1")).isEqualTo(id);
        }
        alice.ecrire(HttpMethod.POST, "/collecte/lancer", periode).andExpect(jsonPath("$.nbLignesMisesAJour").value(1));

        REFUS.put(JETON, new int[]{190, 463});
        ResultActions refus = alice.ecrire(HttpMethod.POST, "/collecte/lancer", periode);
        assertThat(r.andReturn().getResponse().getContentAsString()
                + refus.andReturn().getResponse().getContentAsString() + journal.getAll()).doesNotContain("secret-");

        alice.ecrire(HttpMethod.DELETE, "/pages/" + id + "/acces", null).andExpect(status().isOk());
        alice.ecrire(HttpMethod.POST, "/collecte/lancer-async", periode).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.errors.code").value("JETON_REQUIS"));
    }

    @Test
    void reprendLAncienJetonPuisEffaceLaValeurEnClair() throws Exception {
        Assumptions.assumeTrue(sql.queryForObject("SELECT count(*) FROM configuration_facebook", Integer.class) == 0);
        String id = ajouterEtLireId(alice, PAGE, JETON);
        alice.ecrire(HttpMethod.DELETE, "/pages/" + id + "/acces", null);
        marquerReprise(id);
        String ancien = "secret-" + PAGE + "-ancien";
        sql.update("INSERT INTO configuration_facebook (id, page_id, nom_page, access_token, date_modification) VALUES (1, ?, 'Page', ?, now())", PAGE, ancien);

        REFUS.put(ancien, new int[]{190, 463});
        assertThatThrownBy(() -> pages.reprendreAncienJeton(nomAlice)).isInstanceOf(CompteException.class);
        assertThat(sql.queryForObject("SELECT count(*) FROM configuration_facebook", Integer.class)).isOne();
        // Le même compte rattaché ailleurs ne touche pas à l'ancienne configuration.
        ajouterEtLireId(bruno, PAGE, "secret-" + PAGE + "-b");
        assertThat(sql.queryForObject("SELECT count(*) FROM configuration_facebook", Integer.class)).isOne();

        REFUS.clear();
        assertThat(pages.reprendreAncienJeton(nomAlice)).isEqualTo("Page " + PAGE);
        assertThat(sql.queryForObject("SELECT count(*) FROM configuration_facebook", Integer.class)).isZero();
        alice.ecrire(HttpMethod.POST, "/pages/" + id + "/verifier", null).andExpect(status().isOk());
        assertThat(JETONS_RECUS).contains(ancien);
    }

    @Test
    void rechiffreAvecLaCleActive() throws Exception {
        String id = ajouterEtLireId(alice, PAGE, JETON);
        ChiffrementJetons.JetonChiffre vieux = new ChiffrementJetons("ancienne", CLES).chiffrer(JETON, UUID.fromString(id));
        sql.update("UPDATE acces_facebook SET jeton_chiffre = ?, nonce = ?, version_cle = 'ancienne' WHERE rattachement_id = ?::uuid",
                vieux.contenu(), vieux.nonce(), id);
        assertThat(pages.rechiffrerJetons()).isOne();
        assertThat(pages.rechiffrerJetons()).isZero();
        assertThat(sql.queryForObject("SELECT version_cle FROM acces_facebook WHERE rattachement_id = ?::uuid", String.class, id)).isEqualTo("neuve");
        alice.ecrire(HttpMethod.POST, "/pages/" + id + "/verifier", null).andExpect(jsonPath("$.acces.etatCode").value("PARTIEL"));
    }
}
