package org.example.vinany.weka;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VerdictFiabiliteTest {

    private static VerdictFiabilite.Bloc bloc(double modele, double majoritaire, double recente) {
        return new VerdictFiabilite.Bloc(modele, majoritaire, recente);
    }

    @Test
    void modeleRegulierEstConstant() {
        var c = VerdictFiabilite.constance(List.of(
                bloc(.9, .5, .5), bloc(.8, .6, .6), bloc(.7, .9, .9), bloc(.8, .5, .5), bloc(1, 1, 1)), true);
        assertEquals(new VerdictFiabilite.Constance(4, 3, 1), c);
        assertTrue(c.suffisante());
    }

    @Test
    void cumulFlatteurDuAUnSeulBlocNEstPasConstant() {
        var c = VerdictFiabilite.constance(List.of(
                bloc(.9, .5, .5), bloc(.4, .6, .6), bloc(.5, .7, .7), bloc(.3, .5, .5), bloc(1, 1, 1)), true);
        assertEquals(new VerdictFiabilite.Constance(4, 1, 3), c);
        assertFalse(c.suffisante());
    }

    @Test
    void uneDefaiteSurUnBlocOuLaReferenceEstParfaiteCompte() {
        var c = VerdictFiabilite.constance(List.of(
                bloc(.9, .5, .5), bloc(.8, .6, .6), bloc(.4, .5, .5), bloc(.5, .5, .5), bloc(.8, 1, 1)), true);
        assertEquals(new VerdictFiabilite.Constance(4, 2, 2), c);
        assertFalse(c.suffisante());
    }

    @Test
    void blocsOuLaReferenceEstParfaiteNeComptentPas() {
        var c = VerdictFiabilite.constance(List.of(bloc(1, 1, 1), bloc(1, 1, 1)), true);
        assertEquals(0, c.informatifs());
        assertTrue(c.suffisante());
    }

    @Test
    void laBonneReferenceNaiveEstUtilisee() {
        var c = VerdictFiabilite.constance(List.of(bloc(.8, .9, .5), bloc(.8, .9, .5)), false);
        assertEquals(new VerdictFiabilite.Constance(2, 2, 0), c);
    }

    @Test
    void margeUnilateraleA95Pourcent() {
        assertTrue(VerdictFiabilite.margeSuffisante(.8545, .048, .5454));
        assertTrue(VerdictFiabilite.margeSuffisante(.7454, .059, .5818));
        assertFalse(VerdictFiabilite.margeSuffisante(.66, .06, .58));
    }

    @Test
    void alerteDansLesDeuxSens() {
        assertNull(VerdictFiabilite.alerteEcart(.7454, .829));
        assertTrue(VerdictFiabilite.alerteEcart(.74, .86).contains("dépend de l'époque"));
        assertTrue(VerdictFiabilite.alerteEcart(.8545, .669).contains("plus régulier"));
    }

    @Test
    void leTestFinalNeTrancheQuHorsDeLaMargeDErreur() {
        // 70 posts, 2 réussites de plus que la référence : trop peu pour conclure
        double marge = VerdictFiabilite.margeEcart(14, 12, 70);
        assertEquals(VerdictFiabilite.TestFinal.INCERTAIN, VerdictFiabilite.testFinal(70, 2 / 70.0, marge));
        assertEquals(VerdictFiabilite.TestFinal.CONFIRME,
                VerdictFiabilite.testFinal(70, 20 / 70.0, VerdictFiabilite.margeEcart(25, 5, 70)));
        assertEquals(VerdictFiabilite.TestFinal.CONTREDIT,
                VerdictFiabilite.testFinal(70, -20 / 70.0, VerdictFiabilite.margeEcart(5, 25, 70)));
        // Mêmes résultats partout, ou aucun test : rien n'est confirmé
        assertEquals(VerdictFiabilite.TestFinal.INCERTAIN,
                VerdictFiabilite.testFinal(70, 0, VerdictFiabilite.margeEcart(0, 0, 70)));
        assertEquals(VerdictFiabilite.TestFinal.INCERTAIN, VerdictFiabilite.testFinal(0, Double.NaN, Double.NaN));
    }
}
