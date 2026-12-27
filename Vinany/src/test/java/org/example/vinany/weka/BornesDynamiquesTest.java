package org.example.vinany.weka;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BornesDynamiquesTest {

    private static final BornesDynamiques TROIS = new BornesDynamiques(-0.5, 0.7);

    @Test
    void lesBornesSuiventLeNiveauDeLaPage() {
        assertEquals(Map.of("faible", "0-59", "moyen", "60-200", "eleve", "201+"), TROIS.tranches(Math.log1p(99)));
        assertEquals(Map.of("faible", "0-605", "moyen", "606-2012", "eleve", "2013+"), TROIS.tranches(Math.log1p(999)));
    }

    @Test
    void chaqueValeurEstDansLaTrancheAffichee() {
        for (double niveau : new double[]{0, 0.7, 2, 5, 9}) {
            Map<String, String> tranches = TROIS.tranches(niveau);
            for (int v = 0; v < 500; v++) {
                String plage = tranches.get(TROIS.classer(v, niveau));
                String[] bornes = plage.replace("+", "").split("-");
                assertTrue(v >= Long.parseLong(bornes[0]), plage + " / " + v);
                if (!plage.endsWith("+")) assertTrue(v <= Long.parseLong(bornes[bornes.length - 1]), plage + " / " + v);
            }
        }
    }

    @Test
    void uneTresPetitePageGardeTroisTranchesPossibles() {
        assertEquals(Map.of("faible", "0", "moyen", "1", "eleve", "2+"), TROIS.tranches(0));
    }

    @Test
    void lesTroisGroupesSontEquilibres() {
        Random alea = new Random(1);
        double[] valeurs = alea.doubles(600).map(x -> Math.floor(Math.exp(8 * x))).toArray();
        double[] niveaux = new double[600];
        Arrays.fill(niveaux, 4);
        BornesDynamiques bornes = BornesDynamiques.apprendre(valeurs, niveaux);
        assertEquals(List.of("faible", "moyen", "eleve"), bornes.classes());
        for (String classe : bornes.classes()) {
            long n = Arrays.stream(valeurs).filter(v -> classe.equals(bornes.classer(v, 4))).count();
            assertTrue(n > 180 && n < 220, classe + " : " + n);
        }
    }

    @Test
    void troisGroupesImpossiblesDonnentDeuxClasses() {
        double[] valeurs = new double[100];
        for (int i = 60; i < 100; i++) valeurs[i] = 1; // seulement des 0 et des 1
        assertEquals(List.of("faible", "eleve"), BornesDynamiques.apprendre(valeurs, new double[100]).classes());
    }
}
