package org.example.vinany.controllers;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.example.vinany.weka.ModelQuality;
import org.springframework.http.HttpMethod;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.io.ByteArrayOutputStream;
import java.io.ObjectOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.example.vinany.controllers.MetaSimulee.jeton;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Entraînement en tâche de fond, choix des versions et conseils, avec Meta simulé.
 * Base dédiée avec le script 04 appliqué.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("integration")
@EnabledIfEnvironmentVariable(named = "DB_TEST_URL", matches = ".*test.*",
        disabledReason = "DB_TEST_URL doit désigner une base dont le nom contient « test »")
class ModelesParPageIntegrationTest {

    private static final String PAGE = "990000000011";
    private static final List<String> CIBLES = List.of("reactions_classe", "commentaires_classe", "vues_classe");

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

    private String rattacher(Navigateur n) throws Exception {
        n.page = null;
        n.page = corps(n.ecrire(HttpMethod.POST, "/pages", Map.of("pageId", PAGE, "accessToken", jeton(PAGE, "a")))
                .andExpect(status().isCreated())).get("id").asText();
        return n.page;
    }

    /** Page avec 60 publications, une tous les trois jours. */
    private String preparer(Navigateur n) throws Exception {
        MetaSimulee.PUBLICATIONS.put(PAGE, IntStream.range(0, 60)
                .mapToObj(i -> LocalDate.parse("2026-01-02").plusDays(i * 3L)).toList());
        String page = n.page != null ? n.page : rattacher(n);
        n.ecrire(HttpMethod.POST, "/collecte/lancer", Map.of("since", "2026-01-01", "until", "2026-12-01")).andExpect(status().isOk());
        return page;
    }

    /** Entraîne et renvoie l'identifiant du modèle de chaque cible. */
    private Map<String, Integer> entrainer(Navigateur n) throws Exception {
        Map<String, Integer> ids = new LinkedHashMap<>();
        corps(n.ecrire(HttpMethod.POST, "/entrainement/lancer", null).andExpect(status().isOk())).get("cibles")
                .forEach(c -> ids.put(c.get("cible").asText(), c.get("modeleId").asInt()));
        assertThat(ids).containsOnlyKeys(CIBLES).doesNotContainValue(0);
        return ids;
    }

    private JsonNode attendreLaFin(Navigateur n) throws Exception {
        for (int i = 0; i < 600; i++) {
            JsonNode p = corps(n.lire("/entrainement/progression").andExpect(status().isOk()));
            if (!p.get("enCours").asBoolean()) return p;
            Thread.sleep(50);
        }
        throw new AssertionError("Entraînement sans fin");
    }

    private ResultActions predire(Navigateur n, Map<String, Integer> modeles) throws Exception {
        return n.ecrire(HttpMethod.POST, "/simulation/predire", Map.of("typePost", "photo", "longueurMessage", 40,
                "modelesParCible", modeles));
    }

    private Map<String, Integer> utilises(JsonNode prediction) {
        Map<String, Integer> ids = new LinkedHashMap<>();
        for (String c : CIBLES) ids.put(c, prediction.get(c.replace("_classe", "")).get("modele").get("id").asInt());
        return ids;
    }

    private static Map<String, Integer> avec(Map<String, Integer> ids, String cible, Integer id) {
        Map<String, Integer> copie = new LinkedHashMap<>(ids);
        copie.put(cible, id);
        return copie;
    }

    private ResultActions conseiller(Map<String, Integer> modeles) throws Exception {
        return alice.ecrire(HttpMethod.POST, "/recommandation", Map.of("mode", "RECOMMANDER",
                "cibles", Map.of("reactions_classe", "eleve"), "modelesParCible", modeles));
    }

    /** Ancien enregistrement : le modèle seul, sans entête ni rapport. */
    private void rendreAncien(Integer id) throws Exception {
        byte[] binaire = sql.queryForObject("SELECT modele_binaire FROM modeles_classification_facebook WHERE id = ?", byte[].class, id);
        ByteArrayOutputStream ancien = new ByteArrayOutputStream();
        try (ObjectOutputStream sortie = new ObjectOutputStream(ancien)) {
            sortie.writeObject(ModelQuality.deserialiser(binaire).modele);
        }
        sql.update("UPDATE modeles_classification_facebook SET modele_binaire = ?, compatibilite_code = 'NON_VERIFIE', "
                + "algorithme_code = NULL, verdict_code = NULL WHERE id = ?", ancien.toByteArray(), id);
    }

    // ------------------------------------------------------------------ entraînement

    @Test
    void lEntrainementSePoursuitEnTacheDeFond() throws Exception {
        rattacher(alice);
        alice.lire("/entrainement/progression").andExpect(jsonPath("$.executionId").isEmpty()).andExpect(jsonPath("$.enCours").value(false));
        alice.ecrire(HttpMethod.POST, "/entrainement/lancer-async", null).andExpect(status().isAccepted());
        JsonNode vide = attendreLaFin(alice);
        assertThat(vide.get("etat").asText()).isEqualTo("ERREUR");
        assertThat(vide.get("erreur").asText()).startsWith("Aucune publication disponible pour cette page");

        String page = preparer(alice);
        JsonNode lancee = corps(alice.ecrire(HttpMethod.POST, "/entrainement/lancer-async", null).andExpect(status().isAccepted()));
        assertThat(lancee.get("enCours").asBoolean()).isTrue();
        alice.ecrire(HttpMethod.POST, "/entrainement/lancer-async", null).andExpect(status().isConflict())
                .andExpect(jsonPath("$.errors.code").value("TACHE_EN_COURS"));
        JsonNode fin = attendreLaFin(alice);
        assertThat(fin.get("executionId")).isEqualTo(lancee.get("executionId"));
        assertThat(fin.get("etat").asText()).isEqualTo("TERMINE");
        assertThat(fin.get("resultat").get("nbPublications").asInt()).isEqualTo(60);
        assertThat(fin.get("resultat").get("premierePublication").asText()).isEqualTo("2026-01-02");
        assertThat(corps(alice.lire("/entrainement/dernier-resultat"))).isEqualTo(fin.get("resultat"));
        alice.lire("/entrainement/historique").andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].etat").value("TERMINE")).andExpect(jsonPath("$[1].etat").value("ERREUR"));

        rattacher(bruno);
        bruno.lire("/entrainement/historique").andExpect(jsonPath("$.length()").value(0));
        bruno.lire("/modelesclassificationfacebooks/versions").andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));

        // Le même jeu redonne la même empreinte et les mêmes modèles.
        entrainer(alice);
        assertThat(sql.queryForObject("SELECT count(DISTINCT empreinte_donnees) FROM execution WHERE version_encodeur = '1' "
                + "AND rattachement_id = ?::uuid", Integer.class, page)).isOne();
        assertThat(sql.queryForObject("SELECT count(DISTINCT md5(modele_binaire)) FROM modeles_classification_facebook "
                + "WHERE rattachement_id = ?::uuid", Integer.class, page)).isEqualTo(3);
    }

    @Test
    void unEntrainementPartielGardeLesAutresModeles() throws Exception {
        String page = preparer(alice);
        sql.update("UPDATE donnees_facebook_encoded SET vues = NULL WHERE rattachement_id = ?::uuid", page);
        alice.ecrire(HttpMethod.POST, "/entrainement/lancer-async", null).andExpect(status().isAccepted());
        JsonNode fin = attendreLaFin(alice);
        assertThat(fin.get("etat").asText()).isEqualTo("PARTIEL");
        assertThat(fin.get("resultat").get("cibles").get(2).get("stocke").asBoolean()).isFalse();
        JsonNode p = corps(predire(alice, Map.of()));
        assertThat(p.get("erreur").isNull()).isTrue();
        assertThat(p.get("reactions").get("modele").get("id").asInt()).isPositive();
        assertThat(p.get("vues").get("classePredite").asText()).isEqualTo("inconnue");
        assertThat(p.get("vues").get("modele").isNull()).isTrue();
    }

    // ------------------------------------------------------------------ versions

    @Test
    void chaqueCibleChoisitSaVersion() throws Exception {
        String page = preparer(alice);
        Map<String, Integer> anciens = entrainer(alice);
        sql.update("UPDATE donnees_facebook_encoded SET reactions = reactions * 3 WHERE rattachement_id = ?::uuid", page);
        Map<String, Integer> recents = entrainer(alice);

        JsonNode versions = corps(alice.lire("/modelesclassificationfacebooks/versions").andExpect(status().isOk()));
        assertThat(versions).hasSize(6).allSatisfy(v -> {
            assertThat(v.get("compatibilite").asText()).isEqualTo("COMPATIBLE");
            assertThat(v.get("versionEncodeur").asText()).isEqualTo("1");
            assertThat(v.get("nbPublications").asInt()).isEqualTo(60);
            assertThat(v.get("algorithme").asText()).isIn("J48 contraint", "Random Forest");
            assertThat(v.get("verdict").asText()).isNotBlank();
        });
        assertThat(versions.toString()).doesNotContainIgnoringCase("binaire").doesNotContain(page);

        assertThat(utilises(corps(predire(alice, Map.of())))).isEqualTo(recents);
        JsonNode melange = corps(predire(alice, Map.of("reactions_classe", anciens.get("reactions_classe"))));
        assertThat(utilises(melange)).isEqualTo(avec(recents, "reactions_classe", anciens.get("reactions_classe")));
        assertThat(melange.get("reactions").get("reperes")).isNotEqualTo(corps(predire(alice, Map.of())).get("reactions").get("reperes"));
        // Même brouillon et mêmes versions : même réponse.
        assertThat(corps(predire(alice, utilises(melange)))).isEqualTo(melange);
        // Revenir à la dernière version d'une cible laisse les autres choix en place.
        Map<String, Integer> choix = new HashMap<>(anciens);
        choix.put("reactions_classe", null);
        assertThat(utilises(corps(predire(alice, choix)))).isEqualTo(avec(anciens, "reactions_classe", recents.get("reactions_classe")));

        // À date égale, le plus grand identifiant. Une date absente passe en dernier.
        sql.update("UPDATE modeles_classification_facebook SET date_entrainement = '2026-01-01' WHERE rattachement_id = ?::uuid", page);
        assertThat(utilises(corps(predire(alice, Map.of())))).isEqualTo(recents);
        sql.update("UPDATE modeles_classification_facebook SET date_entrainement = NULL WHERE id = ?", recents.get("vues_classe"));
        assertThat(utilises(corps(predire(alice, Map.of())))).isEqualTo(avec(recents, "vues_classe", anciens.get("vues_classe")));
    }

    @Test
    void unChoixInvalideEstRefuse() throws Exception {
        preparer(alice);
        Map<String, Integer> ids = entrainer(alice);
        preparer(bruno);
        Map<String, Integer> chezBruno = entrainer(bruno);
        for (Integer id : List.of(chezBruno.get("reactions_classe"), 999_999_999)) {
            predire(alice, Map.of("reactions_classe", id)).andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.errors.code").value("MODELE_INTROUVABLE"));
        }
        predire(alice, Map.of("reactions_classe", ids.get("vues_classe"))).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.errors.code").value("MODELE_AUTRE_CIBLE"));
        predire(alice, Map.of("partages_classe", ids.get("vues_classe"))).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.errors.code").value("CIBLE_INCONNUE"));
    }

    @Test
    void unAncienModeleResteVisibleMaisNePreditPlus() throws Exception {
        preparer(alice);
        Map<String, Integer> anciens = entrainer(alice);
        Map<String, Integer> recents = entrainer(alice);
        rendreAncien(recents.get("reactions_classe"));
        rendreAncien(recents.get("vues_classe"));

        JsonNode versions = corps(alice.lire("/modelesclassificationfacebooks/versions").andExpect(status().isOk()));
        assertThat(versions).hasSize(6);
        versions.forEach(v -> assertThat(v.get("utilisable").asBoolean()).isEqualTo(
                v.get("id").asInt() != recents.get("reactions_classe") && v.get("id").asInt() != recents.get("vues_classe")));

        predire(alice, Map.of()).andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.errors.code").value("MODELE_INUTILISABLE"));
        predire(alice, Map.of("reactions_classe", recents.get("reactions_classe"))).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.errors.code").value("MODELE_INCOMPATIBLE"));
        JsonNode p = corps(predire(alice, Map.of("reactions_classe", anciens.get("reactions_classe"))).andExpect(status().isOk()));
        assertThat(p.get("reactions").get("modele").get("id").asInt()).isEqualTo(anciens.get("reactions_classe"));
        assertThat(p.get("vues").get("classePredite").asText()).isEqualTo("inconnue");
        assertThat(p.get("vues").get("avertissement").asText()).contains("ne peut plus être lu");
        alice.lire("/recommandation/objectifs").andExpect(status().isOk())
                .andExpect(jsonPath("$.reactions_classe.modele.utilisable").value(false))
                .andExpect(jsonPath("$.reactions_classe.classes.length()").value(0))
                .andExpect(jsonPath("$.commentaires_classe.classes.length()").value(2));
    }

    // ------------------------------------------------------------------ conseils

    @Test
    void lesConseilsGardentLesModelesAffiches() throws Exception {
        String page = preparer(alice);
        Integer affiche = entrainer(alice).get("reactions_classe");
        JsonNode objectif = corps(alice.lire("/recommandation/objectifs").andExpect(status().isOk())).get("reactions_classe");
        assertThat(objectif.get("modele").get("id").asInt()).isEqualTo(affiche);
        assertThat(corps(alice.lire("/recommandation/classes")).get("reactions_classe")).isEqualTo(objectif.get("classes"));
        assertThat(corps(alice.lire("/recommandation/classes/descriptions")).get("reactions_classe")).isEqualTo(objectif.get("descriptions"));
        Map<String, Integer> choix = Map.of("reactions_classe", affiche);
        int avant = corps(conseiller(choix)).get("correspondances").asInt();
        assertThat(avant).isBetween(5, 40);

        // Un nouvel entraînement change le modèle par défaut, pas celui de l'objectif déjà affiché.
        Integer recent = entrainer(alice).get("reactions_classe");
        assertThat(corps(conseiller(choix)).get("modeles").get("reactions_classe").get("id").asInt()).isEqualTo(affiche);
        assertThat(corps(conseiller(Map.of())).get("modeles").get("reactions_classe").get("id").asInt()).isEqualTo(recent);

        // Classes enregistrées périmées, lignes mélangées et paire absente : les mesures font foi.
        sql.update("UPDATE donnees_facebook_encoded SET reactions_classe = 'eleve', id = 2000000000 - id WHERE rattachement_id = ?::uuid", page);
        assertThat(corps(conseiller(choix)).get("correspondances").asInt()).isEqualTo(avant);
        sql.update("DELETE FROM donnees_facebook_encoded WHERE rattachement_id = ?::uuid AND fb_post_id = ?", page, PAGE + "_1");
        assertThat(corps(conseiller(choix)).get("totalObservations").asInt()).isEqualTo(59);

        // Quatre correspondances ne suffisent pas, cinq suffisent.
        for (int reussies : new int[]{4, 5}) {
            sql.update("UPDATE donnees_facebook_encoded e SET reactions = CASE WHEN r.rang <= ? THEN 1000 ELSE 0 END FROM "
                    + "(SELECT id, row_number() OVER (ORDER BY id) rang FROM donnees_facebook_encoded WHERE rattachement_id = ?::uuid) r "
                    + "WHERE r.id = e.id", reussies, page);
            JsonNode r = corps(conseiller(choix));
            assertThat(r.get("correspondances").asInt()).isEqualTo(reussies);
            assertThat(r.get("supportInsuffisant").asBoolean()).isEqualTo(reussies < 5);
            if (reussies == 5) assertThat(r.get("profilsRecommandes").size()).isLessThanOrEqualTo(3);
        }

        alice.ecrire(HttpMethod.DELETE, "/modelesclassificationfacebooks/" + affiche, null).andExpect(status().isOk());
        conseiller(choix).andExpect(status().isNotFound()).andExpect(jsonPath("$.errors.code").value("MODELE_INTROUVABLE"));
    }

    /** Écart connu : la prédiction estime les vues d'une photo, les conseils ne les visent que pour une vidéo ou un album. */
    @Test
    void lesVuesGardentLeurRegleParEcran() throws Exception {
        preparer(alice);
        entrainer(alice);
        assertThat(corps(predire(alice, Map.of())).get("vues").get("classePredite").asText()).isIn("faible", "moyen", "eleve");
        JsonNode conseils = corps(alice.ecrire(HttpMethod.POST, "/recommandation",
                Map.of("mode", "RECOMMANDER", "cibles", Map.of("vues_classe", "faible"))));
        assertThat(conseils.get("correspondances").asInt()).isGreaterThanOrEqualTo(5);
        assertThat(conseils.get("profilsRecommandes")).isEmpty();
    }
}
