package org.example.vinany.weka;

import org.example.vinany.models.DonneesFacebookEncoded;
import org.example.vinany.services.WekaEntrainementService;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import weka.core.Instances;

import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Du CSV au modèle stocké, sur une page fictive où les vidéos marchent mieux que les photos. */
class ModelQualityTest {

    private static final LocalDateTime DEBUT = LocalDateTime.of(2025, 3, 1, 9, 0);
    private static final String CIBLE = "reactions_classe";

    @TempDir
    static Path dossier;
    private static List<DonneesFacebookEncoded> lignes;
    private static Instances prepare;
    private static ModelQuality.Rapport rapport;
    private static ModelQuality.Lot lot;

    private static DonneesFacebookEncoded post(int i, Random alea) {
        boolean video = alea.nextInt(3) == 0;
        DonneesFacebookEncoded e = new DonneesFacebookEncoded();
        e.setDatePublication(DEBUT.plusDays(i));
        e.setTypePostPhoto(video ? 0.0 : 1.0);
        e.setTypePostVideo(video ? 1.0 : 0.0);
        e.setLongueurMessage((double) alea.nextInt(300));
        e.setReactions(Math.floor((video ? 900 : 60) * (0.5 + alea.nextDouble())));
        e.setCommentaires((double) alea.nextInt(6));
        return e;
    }

    @BeforeAll
    static void entrainer() throws Exception {
        Random alea = new Random(7);
        lignes = new ArrayList<>();
        for (int i = 0; i < 500; i++) lignes.add(post(i, alea));
        String csv = dossier.resolve("encode.csv").toString();
        WekaEntrainementService.genererCsvEncoded(lignes, Map.of(), csv);
        prepare = ModelQuality.preparer(WekaFacebookClassification.charger(csv), CIBLE);
        rapport = ModelQuality.evaluer(prepare, CIBLE);
        lot = ModelQuality.entrainer(prepare, CIBLE, rapport);
    }

    @Test
    void leModeleNeVoitNiLesMesuresNiLesColonnesDeTravail() {
        for (String interdite : List.of("reactions", "commentaires", "vues", "rang_post", "reserve_test",
                "__num", "__niveau", "__reserve", "commentaires_classe", "vues_classe")) {
            assertNull(lot.entete.attribute(interdite), interdite);
        }
        for (String colonne : NiveauPage.colonnes()) assertTrue(lot.entete.attribute(colonne) != null, colonne);
    }

    @Test
    void lesDerniersMoisNeServentQuAuTestFinal() {
        LocalDateTime debut = PartageTemporel.debutReserve(lignes);
        long reservees = lignes.stream().filter(e -> PartageTemporel.estReservee(e, debut)).count();
        assertEquals(reservees, rapport.nbTestFinal);
        assertEquals(prepare.numInstances(), rapport.n + rapport.nbTestFinal);
        assertTrue(rapport.accuracyTestFinal - rapport.baselineTestFinal > rapport.margeTestFinal);
        assertEquals(ModelQuality.FIABLE, rapport.verdict);
    }

    @Test
    void lesPredictionsNettesReussissentMieuxQueLesAutres() {
        assertTrue(rapport.seuilConfiance > 0 && rapport.seuilConfiance <= 1);
        assertTrue(rapport.accuracyConfiante > rapport.accuracyModeree);
    }

    @Test
    void uneInformationInconnueNEstJamaisLueCommeZero() {
        Map<String, String> encode = FacebookEncoder.encodeRow(Map.of("type_post", "photo", "longueur_message", "0"));
        var ligne = FacebookInverseOptimizer.instanceFrom(lot.entete, encode);
        for (String colonne : FacebookEncoder.COLONNES_FACULTATIVES) {
            // Un modèle d'avant publication ne connaît pas les premières heures.
            if (PremieresHeures.colonnes().contains(colonne)) continue;
            assertTrue(ligne.isMissing(lot.entete.attribute(colonne)), colonne);
        }
        assertEquals(1, ligne.value(lot.entete.attribute("sans_texte")));
    }

    @Test
    void lesClassesEnBaseSontCellesDuModele() {
        NiveauPage niveau = new NiveauPage(lignes);
        for (DonneesFacebookEncoded e : lignes) {
            assertEquals(e.getReactionsClasse(), ClassesFacebook.classer(e, "reactions", rapport.bornes,
                    niveau.a(e.getDatePublication())));
        }
    }

    @Test
    void leModeleRelitPreditCommeALEntrainement() throws Exception {
        ModelQuality.Lot relu = ModelQuality.deserialiser(ModelQuality.serialiser(lot.modele, lot.entete, rapport));
        NiveauPage.Instantane niveau = new NiveauPage(lignes).a(DEBUT.plusDays(510));
        assertEquals("eleve", predire(relu, "video", niveau));
        assertTrue(!"eleve".equals(predire(relu, "photo", niveau)));
        assertEquals(relu.rapport.bornes.classes(), List.copyOf(
                relu.rapport.descriptions(niveau.reference(CIBLE)).keySet()));
    }

    private static String predire(ModelQuality.Lot lot, String type, NiveauPage.Instantane niveau) throws Exception {
        Map<String, String> encode = FacebookInverseOptimizer.encoder(
                Map.of("type_post", type, "longueur_message", "100"), niveau);
        double[] p = lot.modele.distributionForInstance(FacebookInverseOptimizer.instanceFrom(lot.entete, encode));
        return lot.entete.classAttribute().value(weka.core.Utils.maxIndex(p));
    }
}
