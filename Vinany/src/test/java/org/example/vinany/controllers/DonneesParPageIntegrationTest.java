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

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.CountDownLatch;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.example.vinany.controllers.MetaSimulee.jeton;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Collecte, listes, modèles et suppression quand deux comptes suivent la même page Facebook.
 * Base dédiée avec le script 04 appliqué.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("integration")
@ExtendWith(OutputCaptureExtension.class)
@EnabledIfEnvironmentVariable(named = "DB_TEST_URL", matches = ".*test.*",
        disabledReason = "DB_TEST_URL doit désigner une base dont le nom contient « test »")
class DonneesParPageIntegrationTest {

    private static final String PAGE = "990000000011";
    private static final List<String> TABLES = List.of("donnees_facebook_encoded", "donnees_facebook_brutes",
            "modeles_classification_facebook", "execution");

    private static HttpServer meta;
    private static Path sorties;

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired JdbcTemplate sql;

    private Navigateur alice;
    private Navigateur bruno;

    @DynamicPropertySource
    static void configurer(DynamicPropertyRegistry r) throws Exception {
        meta = MetaSimulee.demarrer();
        sorties = Files.createTempDirectory("vinany-it");
        r.add("app.meta.graph-url", () -> "http://127.0.0.1:" + meta.getAddress().getPort());
        r.add("app.jetons.cle-active", () -> "essai");
        r.add("app.jetons.cles", () -> "essai:" + Base64.getEncoder().encodeToString(new byte[32]));
        r.add("app.collecte.csv-output-dir", () -> sorties.toString());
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
    }

    @AfterEach
    void nettoyer() {
        MetaSimulee.oublier();
        String pages = "(SELECT r.id FROM rattachement_page r JOIN utilisateur u ON u.id = r.utilisateur_id "
                + "WHERE u.identifiant LIKE 'it-%')";
        for (String t : List.of("donnees_facebook_encoded", "donnees_facebook_brutes", "modeles_classification_facebook",
                "acces_facebook", "execution")) {
            sql.update("DELETE FROM " + t + " WHERE rattachement_id IN " + pages);
        }
        sql.update("DELETE FROM rattachement_page WHERE id IN " + pages);
        sql.update("DELETE FROM utilisateur WHERE identifiant LIKE 'it-%'");
    }

    // ------------------------------------------------------------------ aides

    private JsonNode corps(ResultActions r) throws Exception {
        return json.readTree(r.andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8));
    }

    /** Rattache la page et la rend active. */
    private String rattacher(Navigateur n, String page) throws Exception {
        n.page = null;
        n.page = corps(n.ecrire(HttpMethod.POST, "/pages", Map.of("pageId", page, "accessToken", jeton(page, "a")))
                .andExpect(status().isCreated())).get("id").asText();
        return n.page;
    }

    private JsonNode collecter(Navigateur n, String debut, String fin) throws Exception {
        return corps(n.ecrire(HttpMethod.POST, "/collecte/lancer", Map.of("since", debut, "until", fin))
                .andExpect(status().isOk()));
    }

    private ResultActions rapide(Navigateur n, String jeton, boolean enregistrer) throws Exception {
        return n.ecrire(HttpMethod.POST, "/collecte/rapide", Map.of("pageId", PAGE, "accessToken", jeton,
                "since", "2026-01-01", "until", "2026-03-31", "enregistrer", enregistrer));
    }

    private JsonNode attendreLaFin(Navigateur n) throws Exception {
        for (int i = 0; i < 200; i++) {
            JsonNode p = corps(n.lire("/collecte/progression").andExpect(status().isOk()));
            if (!p.get("enCours").asBoolean()) return p;
            Thread.sleep(50);
        }
        throw new AssertionError("Collecte sans fin");
    }

    private int compter(String table, String page) {
        return sql.queryForObject("SELECT count(*) FROM " + table + " WHERE rattachement_id = ?::uuid", Integer.class, page);
    }

    private int premierId(String table, String page) {
        return sql.queryForObject("SELECT min(id) FROM " + table + " WHERE rattachement_id = ?::uuid", Integer.class, page);
    }

    private Map<String, String> compteurs(String page, String depuis) {
        Map<String, String> valeurs = new TreeMap<>();
        sql.query("SELECT fb_post_id, jours_depuis_dernier_post j, nb_posts_7j s, nb_posts_30j m FROM donnees_facebook_brutes "
                        + "WHERE rattachement_id = ?::uuid AND date_publication >= ?::date",
                l -> { valeurs.put(l.getString("fb_post_id"), l.getString("j") + "/" + l.getString("s") + "/" + l.getString("m")); },
                page, depuis);
        return valeurs;
    }

    private static List<LocalDate> jours(String debut, int nombre, int pas) {
        return IntStream.range(0, nombre).mapToObj(i -> LocalDate.parse(debut).plusDays((long) i * pas)).toList();
    }

    private static List<Path> fichiersDe(String page) throws IOException {
        Path dossier = sorties.resolve(page);
        if (!Files.exists(dossier)) return List.of();
        try (Stream<Path> f = Files.list(dossier)) {
            return f.toList();
        }
    }

    // ------------------------------------------------------------------ collecte

    @Test
    void uneCollecteCourteDonneLesMemesCompteursQueLaComplete() throws Exception {
        MetaSimulee.PUBLICATIONS.put(PAGE, jours("2026-01-02", 45, 2));
        String complete = rattacher(alice, PAGE);
        String courte = rattacher(bruno, PAGE);
        collecter(alice, "2026-01-01", "2026-04-30");
        assertThat(collecter(bruno, "2026-03-01", "2026-03-20").get("nbLignesCreees").asInt()).isEqualTo(10);

        Map<String, String> attendu = compteurs(complete, "2026-03-01");
        Map<String, String> obtenu = compteurs(courte, "2026-01-01");
        assertThat(obtenu).hasSize(10).allSatisfy((post, valeurs) -> assertThat(valeurs).isEqualTo(attendu.get(post)));
        assertThat(obtenu.values()).containsOnly("2/3/15");

        // Relancer une période courte ne modifie pas les valeurs de la collecte complète.
        Map<String, String> avant = compteurs(complete, "2026-01-01");
        assertThat(collecter(alice, "2026-03-01", "2026-03-20").get("nbLignesMisesAJour").asInt()).isEqualTo(10);
        assertThat(compteurs(complete, "2026-01-01")).isEqualTo(avant).hasSize(45);
        assertThat(compter("donnees_facebook_encoded", complete)).isEqualTo(45);
    }

    @Test
    void unLongSilenceUtiliseLaDernierePublicationConnue() throws Exception {
        MetaSimulee.PUBLICATIONS.put(PAGE, List.of(LocalDate.of(2026, 1, 5), LocalDate.of(2026, 5, 5)));
        String page = rattacher(alice, PAGE);
        collecter(alice, "2026-01-01", "2026-01-31");
        collecter(alice, "2026-05-01", "2026-05-31");
        assertThat(compteurs(page, "2026-01-01").values()).containsExactly("null/0/0", "120/0/0");
    }

    @Test
    void unJetonRefuseEnCoursDeCollecteNEcritRien(CapturedOutput journal) throws Exception {
        String page = rattacher(alice, PAGE);
        MetaSimulee.REFUS_MESURES.put(jeton(PAGE, "a"), new int[]{190, 463});
        assertThat(collecter(alice, "2026-01-01", "2026-01-31").get("erreurApi").asText()).isNotBlank();
        assertThat(compter("donnees_facebook_brutes", page)).isZero();
        JsonNode p = corps(alice.lire("/collecte/progression"));
        assertThat(p.get("etape").asText()).isEqualTo("ERREUR");
        assertThat(p + journal.getAll()).doesNotContain("secret-");
    }

    @Test
    void refuseUnePeriodeImpossible() throws Exception {
        String page = rattacher(alice, PAGE);
        for (String[] p : new String[][]{{"2026-02-30", "2026-03-01"}, {"2026-03-02", "2026-03-01"}}) {
            alice.ecrire(HttpMethod.POST, "/collecte/lancer-async", Map.of("since", p[0], "until", p[1]))
                    .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.errors.code").value("PERIODE_INVALIDE"));
        }
        assertThat(compter("execution", page)).isZero();
    }

    @Test
    void uneSeuleTacheParPageEtUneTacheMuetteEstAbandonnee() throws Exception {
        String page = rattacher(alice, PAGE);
        rattacher(bruno, PAGE);
        Map<String, String> periode = Map.of("since", "2026-01-01", "until", "2026-01-31");
        MetaSimulee.attente = new CountDownLatch(1);
        alice.ecrire(HttpMethod.POST, "/collecte/lancer-async", periode).andExpect(status().is2xxSuccessful())
                .andExpect(jsonPath("$.enCours").value(true));
        for (String url : List.of("/collecte/lancer-async", "/entrainement/lancer")) {
            alice.ecrire(HttpMethod.POST, url, periode).andExpect(status().isConflict())
                    .andExpect(jsonPath("$.errors.code").value("TACHE_EN_COURS"));
        }
        rapide(alice, jeton(PAGE, "a"), false).andExpect(status().isConflict());
        alice.ecrire(HttpMethod.DELETE, "/pages/" + page, null).andExpect(status().isConflict());
        alice.ecrire(HttpMethod.DELETE, "/auth/moi", Map.of("motDePasse", Navigateur.MDP)).andExpect(status().isConflict());
        // L'autre compte ne voit pas cette tâche.
        bruno.lire("/collecte/progression").andExpect(jsonPath("$.enCours").value(false));

        sql.update("UPDATE execution SET date_battement = now() - interval '10 minutes' WHERE rattachement_id = ?::uuid", page);
        alice.lire("/collecte/progression").andExpect(jsonPath("$.etape").value("ERREUR"))
                .andExpect(jsonPath("$.erreur").value("La collecte a été interrompue. Relancez-la."));
        MetaSimulee.attente.countDown();
        Thread.sleep(1000);
        assertThat(compter("donnees_facebook_brutes", page)).isZero();
        assertThat(collecter(alice, "2026-01-01", "2026-01-31").get("nbLignesCreees").asInt()).isOne();
    }

    // ------------------------------------------------------------------ démarrage rapide

    @Test
    void leDemarrageRapideNeLaisseAucuneTraceDuJeton(CapturedOutput journal) throws Exception {
        MetaSimulee.PUBLICATIONS.put(PAGE, jours("2026-01-02", 12, 3));
        String jeton = jeton(PAGE, "rapide");
        MetaSimulee.REFUS.put(jeton, new int[]{190, 463});
        rapide(alice, jeton, false).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.errors.code").value("JETON_EXPIRE"));
        alice.lire("/pages").andExpect(jsonPath("$.length()").value(0));

        MetaSimulee.REFUS.clear();
        JsonNode lancee = corps(rapide(alice, jeton, false).andExpect(status().isAccepted()));
        String page = lancee.get("rattachementId").asText();
        alice.page = page;
        JsonNode fin = attendreLaFin(alice);
        assertThat(fin.get("executionId")).isEqualTo(lancee.get("executionId"));
        assertThat(fin.get("resultat").get("nbLignesCreees").asInt()).isEqualTo(12);

        alice.page = null;
        alice.lire("/pages").andExpect(jsonPath("$[0].typeCode").value("NON_ENREGISTREE"))
                .andExpect(jsonPath("$[0].acces").isEmpty()).andExpect(jsonPath("$[0].nbPublications").value(12));
        StringBuilder traces = new StringBuilder(lancee.toString()).append(fin).append(journal.getAll());
        for (String table : sql.queryForList("SELECT table_name FROM information_schema.tables "
                + "WHERE table_schema = 'public' AND table_type = 'BASE TABLE'", String.class)) {
            traces.append(sql.queryForList("SELECT t::text FROM \"" + table + "\" t", String.class));
        }
        assertThat(fichiersDe(page)).hasSize(2);
        for (Path f : fichiersDe(page)) traces.append(Files.readString(f));
        assertThat(traces.toString()).contains(PAGE + "_1").doesNotContain("secret-");

        alice.ecrire(HttpMethod.POST, "/collecte/lancer-async", Map.of("since", "2026-01-01", "until", "2026-01-31"))
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.errors.code").value("JETON_REQUIS"));
    }

    @Test
    void leDemarrageRapideEnregistreSeulementSurDemande() throws Exception {
        rapide(alice, jeton(PAGE, "a"), true).andExpect(status().isAccepted());
        attendreLaFin(alice);
        String page = corps(alice.lire("/pages").andExpect(jsonPath("$[0].typeCode").value("ENREGISTREE"))).get(0).get("id").asText();
        String lire = "SELECT encode(jeton_chiffre, 'hex') FROM acces_facebook WHERE rattachement_id = ?::uuid";
        String avant = sql.queryForObject(lire, String.class, page);
        rapide(alice, jeton(PAGE, "b"), false).andExpect(status().isAccepted())
                .andExpect(jsonPath("$.rattachementId").value(page));
        attendreLaFin(alice);
        assertThat(sql.queryForObject(lire, String.class, page)).isEqualTo(avant);
        assertThat(compter("donnees_facebook_brutes", page)).isOne();
    }

    // ------------------------------------------------------------------ cloisonnement

    @Test
    void lesDonneesDUneAutrePageRestentInvisibles() throws Exception {
        MetaSimulee.PUBLICATIONS.put(PAGE, jours("2026-01-02", 60, 3));
        String chezAlice = rattacher(alice, PAGE);
        String chezBruno = rattacher(bruno, PAGE);
        collecter(alice, "2026-01-01", "2026-12-01");
        collecter(bruno, "2026-01-01", "2026-01-31");

        alice.ecrire(HttpMethod.POST, "/entrainement/lancer", null).andExpect(status().isOk())
                .andExpect(jsonPath("$.erreur").isEmpty()).andExpect(jsonPath("$.cibles.length()").value(3));
        int modeles = compter("modeles_classification_facebook", chezAlice);
        assertThat(modeles).isPositive();
        assertThat(compter("modeles_classification_facebook", chezBruno)).isZero();
        assertThat(sql.queryForObject("SELECT count(*) FROM modeles_classification_facebook m JOIN execution e ON e.id = m.execution_id "
                + "WHERE e.type_code = 'ENTRAINEMENT' AND e.rattachement_id = ?::uuid", Integer.class, chezAlice)).isEqualTo(modeles);

        Map<String, String> tables = Map.of("donneesfacebookbrutes", "donnees_facebook_brutes",
                "donneesfacebookencodeds", "donnees_facebook_encoded",
                "modelesclassificationfacebooks", "modeles_classification_facebook");
        for (Map.Entry<String, String> t : tables.entrySet()) {
            String url = "/" + t.getKey();
            int chezLui = compter(t.getValue(), chezBruno);
            int id = premierId(t.getValue(), chezAlice);
            // Une liste vide répond 404, sans contenu.
            assertThat(corps(bruno.lire(url + "?size=200")).path("data").path("page").path("totalElements").asInt()).as(url).isEqualTo(chezLui);
            bruno.lire(url + "/" + id).andExpect(status().isNotFound());
            JsonNode fiche = corps(alice.lire(url + "/" + id).andExpect(status().isOk())).get("data");
            assertThat(fiche.has("rattachementId") || fiche.has("modeleBinaire") || fiche.has("executionId")).isFalse();
            bruno.ecrire(HttpMethod.PUT, url + "/" + id, fiche).andExpect(status().isNotFound());
            bruno.ecrire(HttpMethod.DELETE, url + "/" + id, null).andExpect(status().isOk());
            alice.lire(url + "/" + id).andExpect(status().isOk());

            // L'export relit la base : ni ligne d'une autre page, ni valeur envoyée par le navigateur.
            List<?> demande = List.of(Map.of("id", id, "variableCible", "falsifiée", "typePost", "falsifié"));
            String autre = bruno.ecrire(HttpMethod.POST, url + "/export/csv", demande).andExpect(status().isOk())
                    .andReturn().getResponse().getContentAsString();
            assertThat(autre.lines().count()).isLessThanOrEqualTo(1);
            String sien = alice.ecrire(HttpMethod.POST, url + "/export/csv", demande).andExpect(status().isOk())
                    .andReturn().getResponse().getContentAsString();
            assertThat(sien.lines().count()).isEqualTo(2);
            assertThat(sien.toLowerCase()).doesNotContain("falsifi").doesNotContain("binaire").doesNotContain("rattachement");
        }

        bruno.lire("/entrainement/dernier-resultat").andExpect(content().string(""));
        alice.lire("/entrainement/dernier-resultat").andExpect(jsonPath("$.cibles.length()").value(3));
        bruno.ecrire(HttpMethod.POST, "/simulation/predire", Map.of("typePost", "photo")).andExpect(jsonPath("$.erreur").isNotEmpty());
        alice.ecrire(HttpMethod.POST, "/simulation/predire", Map.of("typePost", "photo")).andExpect(jsonPath("$.erreur").isEmpty());
        Map<String, Object> objectif = Map.of("mode", "RECOMMANDER", "cibles", Map.of("reactions_classe", "eleve"));
        bruno.ecrire(HttpMethod.POST, "/recommandation", objectif).andExpect(jsonPath("$.erreur").isNotEmpty());
        alice.ecrire(HttpMethod.POST, "/recommandation", objectif).andExpect(jsonPath("$.erreur").isEmpty())
                .andExpect(jsonPath("$.totalObservations").value(60));
    }

    @Test
    void unModeleNeVientQueDeLEntrainement() throws Exception {
        MetaSimulee.PUBLICATIONS.put(PAGE, jours("2026-01-02", 60, 3));
        String page = rattacher(alice, PAGE);
        collecter(alice, "2026-01-01", "2026-12-01");
        alice.ecrire(HttpMethod.POST, "/entrainement/lancer", null).andExpect(status().isOk());
        String url = "/modelesclassificationfacebooks";
        alice.ecrire(HttpMethod.POST, url, Map.of("nomModele", "x", "variableCible", "vues_classe", "modeleBinaire", "AAAA"))
                .andExpect(status().isGone()).andExpect(jsonPath("$.errors.code").value("ROUTE_RETIREE"));

        int id = premierId("modeles_classification_facebook", page);
        String lire = "SELECT md5(modele_binaire) || variable_cible || accuracy || date_entrainement FROM modeles_classification_facebook WHERE id = ?";
        String avant = sql.queryForObject(lire, String.class, id);
        alice.ecrire(HttpMethod.PUT, url + "/" + id, Map.of("nomModele", "Mon modèle", "accuracy", 100, "variableCible", "autre",
                "modeleBinaire", "AAAA")).andExpect(status().isOk()).andExpect(jsonPath("$.data.nomModele").value("Mon modèle"));
        assertThat(sql.queryForObject(lire, String.class, id)).isEqualTo(avant);
        alice.ecrire(HttpMethod.PUT, url + "/" + id, Map.of("nomModele", " ")).andExpect(status().isBadRequest());
    }

    // ------------------------------------------------------------------ suppression

    @Test
    void laSuppressionEffaceToutPourCeCompteSeulement() throws Exception {
        MetaSimulee.PUBLICATIONS.put(PAGE, jours("2026-01-02", 60, 3));
        String chezAlice = rattacher(alice, PAGE);
        String chezBruno = rattacher(bruno, PAGE);
        for (Navigateur n : List.of(alice, bruno)) {
            collecter(n, "2026-01-01", "2026-12-01");
            n.ecrire(HttpMethod.POST, "/entrainement/lancer", null).andExpect(status().isOk());
        }
        List<Integer> avant = TABLES.stream().map(t -> compter(t, chezBruno)).toList();
        assertThat(avant).doesNotContain(0);
        assertThat(fichiersDe(chezAlice)).hasSize(3);

        // Une publication retirée de la liste brute part aussi des données encodées.
        int id = premierId("donnees_facebook_brutes", chezAlice);
        alice.ecrire(HttpMethod.DELETE, "/donneesfacebookbrutes/" + id, null).andExpect(status().isOk());
        assertThat(compter("donnees_facebook_brutes", chezAlice)).isEqualTo(59);
        assertThat(compter("donnees_facebook_encoded", chezAlice)).isEqualTo(59);

        alice.ecrire(HttpMethod.DELETE, "/pages/" + chezAlice, null).andExpect(status().isNoContent());
        for (String t : TABLES) assertThat(compter(t, chezAlice)).as(t).isZero();
        assertThat(sorties.resolve(chezAlice)).doesNotExist();
        assertThat(TABLES.stream().map(t -> compter(t, chezBruno)).toList()).isEqualTo(avant);
        assertThat(fichiersDe(chezBruno)).hasSize(3);

        bruno.ecrire(HttpMethod.DELETE, "/auth/moi", Map.of("motDePasse", Navigateur.MDP)).andExpect(status().isNoContent());
        for (String t : TABLES) assertThat(compter(t, chezBruno)).as(t).isZero();
        assertThat(sorties.resolve(chezBruno)).doesNotExist();
    }
}
