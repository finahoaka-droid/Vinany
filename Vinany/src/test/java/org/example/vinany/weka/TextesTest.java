package org.example.vinany.weka;

import org.example.vinany.dto.SimulationRequest;
import org.example.vinany.models.DonneesFacebookEncoded;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Mise en forme des textes et ressemblance avec les textes passés. */
class TextesTest {

    private static final LocalDateTime DEBUT = LocalDateTime.of(2025, 3, 1, 9, 0);

    @Test
    void laMiseEnFormeEstMesureeCaractereParCaractere() {
        Map<String, Double> m = StyleTexte.mesurer("ABcd 🎬 !\n12 ❤");
        assertEquals(2, m.get("nb_emojis"));
        assertEquals(1, m.get("nb_sauts_ligne"));
        assertEquals(1, m.get("nb_exclamations"));
        assertEquals(2, m.get("nb_chiffres"));
        assertEquals(2.0 / 13, m.get("part_majuscules"), 1e-9);
        assertEquals(0, StyleTexte.mesurer("").get("part_majuscules"));
        assertTrue(StyleTexte.mesurer(null).isEmpty());
    }

    @Test
    void unBrouillonSansTexteNInventeRien() {
        SimulationRequest requete = new SimulationRequest();
        assertFalse(requete.toRawMap().containsKey("nb_emojis"));
        requete.setMessage("Bonjour !");
        requete.setReel(true); // une photo n'est jamais un reel
        assertEquals("1.0", requete.toRawMap().get("nb_exclamations"));
        assertEquals("false", requete.toRawMap().get("reel"));
        requete.setTypePost("video");
        assertEquals("true", requete.toRawMap().get("reel"));
    }

    /** Un post sur deux annonce un concert (10 fois plus de réactions), l'autre une réunion. */
    private static TextesProches historique(int n, Map<String, String> textes) {
        List<DonneesFacebookEncoded> lignes = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            DonneesFacebookEncoded e = new DonneesFacebookEncoded();
            e.setFbPostId("p" + i);
            e.setDatePublication(DEBUT.plusDays(i));
            e.setReactions(i % 2 == 0 ? 1000.0 : 100.0);
            e.setCommentaires(5.0);
            lignes.add(e);
            textes.put("p" + i, i % 2 == 0 ? "Grand concert gospel ce soir " + i : "Réunion du comité mardi " + i);
        }
        return new TextesProches(lignes, textes, new NiveauPage(lignes));
    }

    @Test
    void unTexteHeriteDuResultatDesTextesQuiLuiRessemblent() {
        TextesProches proches = historique(120, new HashMap<>());
        LocalDateTime date = DEBUT.plusDays(130);
        double concert = proches.a(date, "Concert gospel demain").get("proches_reactions");
        double reunion = proches.a(date, "Réunion mardi prochain").get("proches_reactions");
        assertTrue(concert > reunion + 1, concert + " / " + reunion);
        assertTrue(proches.a(date, "Concert gospel demain").get("proches_vues").isNaN());
    }

    @Test
    void seulesLesPublicationsAssezAnciennesComptent() {
        Map<String, String> textes = new HashMap<>();
        TextesProches proches = historique(120, textes);
        LocalDateTime date = DEBUT.plusDays(100);
        // Un texte unique publié la veille : il ne doit pas se retrouver lui-même
        assertEquals(1, proches.a(DEBUT.plusDays(119), textes.get("p100")).get("proches_similarite"), 1e-9);
        assertTrue(proches.a(date, textes.get("p100")).get("proches_similarite") < 1 - 1e-6);
        assertTrue(proches.a(DEBUT.plusDays(20), "Concert").get("proches_reactions").isNaN());
    }

    @Test
    void unTexteVideOuInconnuResteSansVoisins() {
        TextesProches proches = historique(120, new HashMap<>());
        assertTrue(proches.a(DEBUT.plusDays(130), "").get("proches_reactions").isNaN());
        assertEquals("", proches.variables(DEBUT.plusDays(130), null).get("proches_similarite"));
    }
}
