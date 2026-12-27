package org.example.vinany.weka;

import org.example.vinany.models.DonneesFacebookEncoded;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NiveauPageTest {

    private static final LocalDateTime DEBUT = LocalDateTime.of(2025, 3, 1, 9, 0);

    private static DonneesFacebookEncoded post(LocalDateTime date, String type, double mesure) {
        DonneesFacebookEncoded e = new DonneesFacebookEncoded();
        e.setDatePublication(date);
        e.setTypePostPhoto("photo".equals(type) ? 1.0 : 0.0);
        e.setTypePostVideo("video".equals(type) ? 1.0 : 0.0);
        e.setReactions(mesure);
        e.setCommentaires(mesure);
        e.setVues(mesure);
        return e;
    }

    private static List<DonneesFacebookEncoded> quotidiens(int n, double mesure) {
        List<DonneesFacebookEncoded> posts = new ArrayList<>();
        for (int i = 0; i < n; i++) posts.add(post(DEBUT.plusDays(i), "photo", mesure));
        return posts;
    }

    @Test
    void lesPublicationsDesSeptDerniersJoursSontIgnorees() {
        List<DonneesFacebookEncoded> posts = quotidiens(20, 10);
        LocalDateTime date = DEBUT.plusDays(20);
        double avant = new NiveauPage(posts).a(date).reference("reactions_classe");
        for (int i = 14; i < 20; i++) posts.get(i).setReactions(100000.0); // jours 14 à 19 : trop récents
        assertEquals(avant, new NiveauPage(posts).a(date).reference("reactions_classe"));
        assertEquals(Math.log1p(10), avant, 1e-9);
    }

    @Test
    void lOrdreDesLignesNeChangeRien() {
        List<DonneesFacebookEncoded> posts = new ArrayList<>();
        for (int i = 0; i < 60; i++) posts.add(post(DEBUT.plusDays(i), i % 3 == 0 ? "video" : "photo", i * 7 % 50));
        Map<String, Double> attendu = new NiveauPage(posts).a(DEBUT.plusDays(60)).variables("video");
        Collections.shuffle(posts, new Random(3));
        assertEquals(attendu, new NiveauPage(posts).a(DEBUT.plusDays(60)).variables("video"));
        assertEquals(NiveauPage.colonnes(), List.copyOf(attendu.keySet()));
    }

    @Test
    void lesVuesDAvant2025NeComptentPas() {
        DonneesFacebookEncoded ancien = post(LocalDateTime.of(2024, 12, 31, 23, 0), "photo", 5);
        assertNull(NiveauPage.mesure(ancien, "vues"));
        assertEquals(5.0, NiveauPage.mesure(ancien, "reactions"));
        assertEquals(5.0, NiveauPage.mesure(post(LocalDateTime.of(2025, 1, 1, 0, 0), "photo", 5), "vues"));
    }

    @Test
    void unNiveauInconnuResteAbsent() {
        NiveauPage.Instantane vide = new NiveauPage(List.of()).a(DEBUT);
        assertTrue(Double.isNaN(vide.reference("vues_classe")));
        assertEquals("", vide.completer(Map.of(), "photo").get("niveau_vues_recent"));
        assertNotNull(vide.avertissement());
    }

    @Test
    void uneCollecteAncienneEstSignalee() {
        NiveauPage niveau = new NiveauPage(quotidiens(20, 10));
        assertNull(niveau.a(DEBUT.plusDays(40)).avertissement());
        assertNotNull(niveau.a(DEBUT.plusDays(60)).avertissement());
    }

    @Test
    void laReserveGardeLesDerniersMois() {
        List<DonneesFacebookEncoded> posts = quotidiens(730, 10);
        LocalDateTime debut = PartageTemporel.debutReserve(posts);
        assertEquals(DEBUT.plusDays(729).minusMonths(3), debut);
        assertTrue(PartageTemporel.estReservee(posts.get(729), debut));
    }

    @Test
    void unePetitePageGardeDeQuoiApprendre() {
        List<DonneesFacebookEncoded> cent = quotidiens(100, 10);
        LocalDateTime debut = PartageTemporel.debutReserve(cent);
        assertEquals(20, cent.stream().filter(e -> PartageTemporel.estReservee(e, debut)).count());
        assertNull(PartageTemporel.debutReserve(quotidiens(60, 10)));
    }
}
