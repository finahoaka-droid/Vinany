package org.example.vinany.weka;

import org.example.vinany.models.DonneesFacebookEncoded;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ClassesFacebookTest {

    private static DonneesFacebookEncoded ligne(Double reactions, Double commentaires, Double vues) {
        DonneesFacebookEncoded e = new DonneesFacebookEncoded();
        e.setReactions(reactions);
        e.setCommentaires(commentaires);
        e.setVues(vues);
        return e;
    }

    @Test
    void uneMesureAbsenteNEstPasLueCommeZero() {
        List<DonneesFacebookEncoded> lignes = new ArrayList<>();
        for (double r : new double[]{10, 20, 30, 40, 50}) lignes.add(ligne(r, 1.0, 100.0 * r));
        DonneesFacebookEncoded sansMesure = ligne(null, null, null);
        lignes.add(sansMesure);

        ClassesFacebook.appliquer(lignes);

        assertEquals(ClassesFacebook.NON_APPLICABLE, sansMesure.getReactionsClasse());
        assertEquals(ClassesFacebook.NON_APPLICABLE, sansMesure.getCommentairesClasse());
        assertEquals(ClassesFacebook.NON_APPLICABLE, sansMesure.getVuesClasse());
    }

    @Test
    void laLigneSansMesureNeDeplacePasLeSeuil() {
        List<DonneesFacebookEncoded> avec = new ArrayList<>();
        List<DonneesFacebookEncoded> sans = new ArrayList<>();
        for (double r : new double[]{10, 20, 30, 40, 50}) {
            avec.add(ligne(r, 0.0, 100.0));
            sans.add(ligne(r, 0.0, 100.0));
        }
        // trois lignes sans réactions : lues comme 0, elles feraient tomber la médiane à 20
        for (int i = 0; i < 3; i++) avec.add(ligne(null, 0.0, 100.0));

        ClassesFacebook.appliquer(avec);
        ClassesFacebook.appliquer(sans);

        for (int i = 0; i < 5; i++) {
            assertEquals(sans.get(i).getReactionsClasse(), avec.get(i).getReactionsClasse());
        }
    }

    @Test
    void aucuneMesureDuToutDonneNonApplicablePartout() {
        List<DonneesFacebookEncoded> lignes = List.of(ligne(null, null, null), ligne(null, null, null));
        ClassesFacebook.appliquer(lignes);
        for (DonneesFacebookEncoded e : lignes) {
            assertEquals(ClassesFacebook.NON_APPLICABLE, e.getReactionsClasse());
        }
    }

    @Test
    void lesTranchesEnregistreesRedonnentLesMemesClasses() {
        for (double seuil : new double[]{0, 1, 16.5}) {
            for (double v = 0; v < 40; v++) {
                assertEquals(FacebookEncoder.classifierReactions(v, seuil),
                        FacebookEncoder.classerSelonTranches(v, FacebookEncoder.decrireReactions(seuil)));
            }
        }
        for (List<Long> seuils : List.of(List.<Long>of(), List.of(1L), List.of(1L, 2L), List.of(10L, 25L))) {
            for (double v = 0; v < 40; v++) {
                assertEquals(FacebookEncoder.classifierVues(v, seuils),
                        FacebookEncoder.classerSelonTranches(v, FacebookEncoder.decrireVues(seuils)));
            }
        }
    }
}
