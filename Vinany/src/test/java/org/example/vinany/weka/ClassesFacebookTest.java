package org.example.vinany.weka;

import org.example.vinany.models.DonneesFacebookEncoded;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class ClassesFacebookTest {

    private static final LocalDateTime DEBUT = LocalDateTime.of(2025, 3, 1, 9, 0);

    private static DonneesFacebookEncoded ligne(Double reactions, Double commentaires, Double vues) {
        DonneesFacebookEncoded e = new DonneesFacebookEncoded();
        e.setReactions(reactions);
        e.setCommentaires(commentaires);
        e.setVues(vues);
        return e;
    }

    /** Une publication par jour, de valeurs variées. */
    private static List<DonneesFacebookEncoded> page(int n, double facteur) {
        List<DonneesFacebookEncoded> lignes = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            double v = facteur * (10 + i * 37 % 90);
            DonneesFacebookEncoded e = ligne(v, v, v);
            e.setDatePublication(DEBUT.plusDays(i));
            lignes.add(e);
        }
        return lignes;
    }

    @Test
    void uneMesureAbsenteNEstPasLueCommeZero() {
        List<DonneesFacebookEncoded> lignes = page(80, 1);
        DonneesFacebookEncoded sansMesure = lignes.get(50);
        sansMesure.setReactions(null);
        sansMesure.setVues(null);

        ClassesFacebook.appliquer(lignes);

        assertEquals(ClassesFacebook.NON_APPLICABLE, sansMesure.getReactionsClasse());
        assertEquals(ClassesFacebook.NON_APPLICABLE, sansMesure.getVuesClasse());
        assertNotEquals(ClassesFacebook.NON_APPLICABLE, sansMesure.getCommentairesClasse());
    }

    @Test
    void lesPremieresPublicationsNOntPasDeNiveau() {
        List<DonneesFacebookEncoded> lignes = page(80, 1);
        ClassesFacebook.appliquer(lignes);
        assertEquals(ClassesFacebook.NON_APPLICABLE, lignes.get(0).getReactionsClasse());
        assertNotEquals(ClassesFacebook.NON_APPLICABLE, lignes.get(79).getReactionsClasse());
    }

    @Test
    void uneChuteDuNiveauNeClassePasToutEnFaible() {
        List<DonneesFacebookEncoded> lignes = page(200, 1);
        for (int i = 100; i < 200; i++) lignes.get(i).setReactions(lignes.get(i).getReactions() * 0.1);

        ClassesFacebook.appliquer(lignes);

        // Une fois le nouveau niveau installé, les trois classes sont de nouveau présentes.
        assertEquals(3, lignes.subList(150, 200).stream()
                .map(DonneesFacebookEncoded::getReactionsClasse).distinct().count());
    }

    @Test
    void lesDerniersMoisNeDeplacentPasLesBornes() {
        List<DonneesFacebookEncoded> lignes = page(600, 1);
        List<DonneesFacebookEncoded> modifiees = page(600, 1);
        modifiees.get(599).setReactions(1_000_000.0);

        ClassesFacebook.appliquer(lignes);
        ClassesFacebook.appliquer(modifiees);

        for (int i = 0; i < 599; i++) {
            assertEquals(lignes.get(i).getReactionsClasse(), modifiees.get(i).getReactionsClasse());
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
}
