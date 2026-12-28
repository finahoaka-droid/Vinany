package org.example.vinany.services;

import org.example.vinany.dto.SuiviResultat;
import org.example.vinany.models.DonneesFacebookEncoded;
import org.example.vinany.models.EstimationPublication;
import org.example.vinany.models.PublicationSuivie;
import org.example.vinany.services.FacebookGraphApiService.PremiersCommentaires;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SuiviServiceTest {

    private static final LocalDateTime PUBLICATION = LocalDateTime.of(2026, 12, 1, 10, 0);

    private static EstimationPublication estimation(int moment, String classe, LocalDateTime date) {
        EstimationPublication e = new EstimationPublication();
        e.setVariableCible("commentaires_classe");
        e.setMomentHeures(moment);
        e.setClasse(classe);
        e.setProbabilite(60.0);
        e.setSeuilBas(2L);
        e.setSeuilHaut(9L);
        e.setDateEstimation(date);
        return e;
    }

    private static PublicationSuivie publication() {
        PublicationSuivie p = new PublicationSuivie();
        p.setFbPostId("page_1");
        p.setDatePublication(PUBLICATION);
        return p;
    }

    @Test
    void lesCommentairesSontComptesJusquALHeureDemandee() {
        PremiersCommentaires p = new PremiersCommentaires("page_1", PUBLICATION, List.of(
                PUBLICATION.plusMinutes(5), PUBLICATION.plusHours(3), PUBLICATION.plusHours(3).plusSeconds(1),
                PUBLICATION.plusHours(30)));
        assertEquals(2, p.avant(3));
        assertEquals(3, p.avant(24));
        assertEquals(LocalDateTime.of(2026, 12, 1, 7, 0), FacebookGraphApiService.dateUtc("2026-12-01T10:00:00+0300"));
    }

    @Test
    void unReleveTropTardifNeCompletePasLaMesure() {
        assertFalse(SuiviService.aTemps(PUBLICATION, 3, PUBLICATION.plusMinutes(179)));
        assertTrue(SuiviService.aTemps(PUBLICATION, 3, PUBLICATION.plusMinutes(200)));
        assertFalse(SuiviService.aTemps(PUBLICATION, 3, PUBLICATION.plusHours(4)));
        assertTrue(SuiviService.aTemps(PUBLICATION, 24, PUBLICATION.plusHours(25)));
    }

    @Test
    void leResultatReelEstCompareAuxBornesFigees() {
        DonneesFacebookEncoded reel = new DonneesFacebookEncoded();
        reel.setDatePublication(PUBLICATION);
        reel.setCommentaires(12.0);
        SuiviResultat.Cible c = SuiviService.detail(publication(), "commentaires_classe", List.of(
                estimation(24, "eleve", PUBLICATION.plusHours(25)),
                estimation(0, "faible", PUBLICATION.plusDays(6).plusHours(12))), reel);
        assertEquals("eleve", c.classeReelle());
        assertEquals(0, c.estimations().get(0).momentHeures());
        assertFalse(c.estimations().get(0).juste());
        assertTrue(c.estimations().get(0).tardive());
        assertTrue(c.estimations().get(1).juste());
        assertFalse(c.estimations().get(1).tardive());
    }

    @Test
    void sansCollecteLeResultatResteInconnu() {
        SuiviResultat.Cible c = SuiviService.detail(publication(), "commentaires_classe",
                List.of(estimation(0, "faible", PUBLICATION)), null);
        assertNull(c.valeurReelle());
        assertNull(c.classeReelle());
        assertNull(c.estimations().get(0).juste());
    }
}
