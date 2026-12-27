package org.example.vinany.services;

import org.example.vinany.exception.CompteException;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class LimiteurTentativesTest {

    private Instant maintenant = Instant.parse("2026-12-27T12:00:00Z");
    private final LimiteurTentatives limiteur = new LimiteurTentatives(new Clock() {
        @Override public ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(ZoneId zone) { return this; }
        @Override public Instant instant() { return maintenant; }
    });

    private void echouer(String compte, String adresse, int fois) {
        for (int i = 0; i < fois; i++) limiteur.noterEchec(compte, adresse);
    }

    @Test
    void bloqueUnCompteApresCinqEchecsPuisLeLibere() {
        echouer("alice", "a", LimiteurTentatives.MAX_PAR_COMPTE - 1);
        assertDoesNotThrow(() -> limiteur.verifier("alice", "a"));
        echouer("alice", "a", 1);
        assertThrows(CompteException.class, () -> limiteur.verifier("alice", "a"));
        assertDoesNotThrow(() -> limiteur.verifier("bruno", "a"));
        assertDoesNotThrow(() -> limiteur.verifier("alice", "b"));

        maintenant = maintenant.plus(LimiteurTentatives.ATTENTE);
        assertDoesNotThrow(() -> limiteur.verifier("alice", "a"));
    }

    @Test
    void uneReussiteEffaceLesEchecsDuCompte() {
        echouer("alice", "a", LimiteurTentatives.MAX_PAR_COMPTE - 1);
        limiteur.noterReussite("alice", "a");
        echouer("alice", "a", LimiteurTentatives.MAX_PAR_COMPTE - 1);
        assertDoesNotThrow(() -> limiteur.verifier("alice", "a"));
    }

    @Test
    void bloqueUneAdresseQuiEssaieDeNombreuxComptes() {
        for (int i = 0; i < LimiteurTentatives.MAX_PAR_ADRESSE; i++) limiteur.noterEchec("compte" + i, "a");
        assertThrows(CompteException.class, () -> limiteur.verifier("autre", "a"));
    }
}
