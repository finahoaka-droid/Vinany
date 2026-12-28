package org.example.vinany.weka;

import org.example.vinany.models.DonneesFacebookEncoded;
import org.example.vinany.services.WekaEntrainementService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import weka.core.Instances;

import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PremieresHeuresTest {

    private static final LocalDateTime DEBUT = LocalDateTime.of(2025, 3, 1, 9, 0);

    private static DonneesFacebookEncoded post(int i) {
        DonneesFacebookEncoded e = new DonneesFacebookEncoded();
        e.setFbPostId("page_" + i);
        e.setDatePublication(DEBUT.plusDays(i));
        e.setTypePostPhoto(1.0);
        e.setLongueurMessage(10.0);
        return e;
    }

    @Test
    void lHabitudeNeVoitQueLesPublicationsDAuMoinsSeptJours() {
        List<DonneesFacebookEncoded> lignes = new ArrayList<>();
        Map<String, Map<Integer, Integer>> recus = new HashMap<>();
        for (int i = 0; i < 20; i++) {
            lignes.add(post(i));
            recus.put("page_" + i, Map.of(3, i < 10 ? 4 : 500));
        }
        PremieresHeures premieres = new PremieresHeures(lignes, recus);
        // Le 16e jour, seules les dix premières publications ont au moins sept jours.
        Map<String, Double> v = premieres.a(DEBUT.plusDays(16), 3, 9);
        assertEquals(Math.log1p(9), v.get("premiers_commentaires_3h"), 1e-9);
        assertEquals(Math.log1p(9) - Math.log1p(4), v.get("premiers_ecart_3h"), 1e-9);
    }

    @Test
    void uneMesureInconnueNEstJamaisLueCommeZero() {
        PremieresHeures premieres = new PremieresHeures(List.of(post(0)), Map.of());
        assertTrue(premieres.a(DEBUT.plusDays(30), 24, null).values().stream().allMatch(v -> v.isNaN()));
        assertTrue(premieres.a(DEBUT.plusDays(30), 24, 5).get("premiers_ecart_24h").isNaN());
    }

    @Test
    void leModeleDeSuiviNEstRetenuQueSIlApporteQuelqueChose(@TempDir Path dossier) throws Exception {
        Random alea = new Random(3);
        List<DonneesFacebookEncoded> lignes = new ArrayList<>();
        Map<String, Map<Integer, Integer>> recus = new HashMap<>();
        for (int i = 0; i < 400; i++) {
            DonneesFacebookEncoded e = post(i);
            int commentaires = alea.nextInt(60);
            e.setLongueurMessage((double) alea.nextInt(300));
            e.setCommentaires((double) commentaires);
            e.setReactions((double) alea.nextInt(200));
            lignes.add(e);
            if (i > 0) recus.put(e.getFbPostId(), Map.of(3, commentaires / 4, 24, commentaires / 2));
        }
        String csv = dossier.resolve("encode.csv").toString();
        WekaEntrainementService.genererCsvEncoded(lignes, Map.of(), recus, csv);
        Instances data = WekaFacebookClassification.charger(csv);

        Instances suivi = ModelQuality.preparer(data, "commentaires_classe", 3);
        assertNotNull(suivi.attribute("premiers_commentaires_3h"));
        assertNull(suivi.attribute("premiers_commentaires_24h"), "une mesure plus tardive serait une fuite");
        ModelQuality.Rapport utile = ModelQuality.evaluerSuivi(suivi, "commentaires_classe", 3);
        assertTrue(utile.apportePremieresHeures());
        assertEquals(3, utile.momentHeures);

        ModelQuality.Rapport inutile = ModelQuality.evaluerSuivi(
                ModelQuality.preparer(data, "reactions_classe", 3), "reactions_classe", 3);
        assertFalse(inutile.apportePremieresHeures());

        Instances avant = ModelQuality.preparer(data, "commentaires_classe");
        for (String colonne : PremieresHeures.colonnes()) assertNull(avant.attribute(colonne), colonne);
        ModelQuality.Lot relu = ModelQuality.deserialiser(serialiser(suivi, utile));
        assertEquals(utile.gainPremieresHeures, relu.rapport.gainPremieresHeures);
    }

    private static byte[] serialiser(Instances suivi, ModelQuality.Rapport rapport) throws Exception {
        ModelQuality.Lot lot = ModelQuality.entrainer(suivi, rapport.cible, rapport);
        return ModelQuality.serialiser(lot.modele, lot.entete, rapport);
    }
}
