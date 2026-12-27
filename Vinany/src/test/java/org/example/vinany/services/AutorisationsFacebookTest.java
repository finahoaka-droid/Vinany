package org.example.vinany.services;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AutorisationsFacebookTest {

    private static final class Horloge extends Clock {
        private Instant maintenant = Instant.parse("2026-12-28T08:00:00Z");
        @Override public ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(ZoneId zone) { return this; }
        @Override public Instant instant() { return maintenant; }
    }

    private final Horloge horloge = new Horloge();
    private final AutorisationsFacebook autorisations = new AutorisationsFacebook(horloge);

    @Test
    void expireAuBoutDeDixMinutes() {
        String etat = autorisations.demander(null);
        String ref = autorisations.proposer(null, List.of(), List.of());
        assertThat(etat).hasSize(43).isNotEqualTo(ref);
        horloge.maintenant = horloge.maintenant.plus(AutorisationsFacebook.DUREE).minus(Duration.ofSeconds(1));
        assertThat(autorisations.lire(ref)).isNotNull();
        horloge.maintenant = horloge.maintenant.plusSeconds(1);
        assertThat(autorisations.lire(ref)).isNull();
        assertThat(autorisations.retirer(etat)).isNull();
    }

    @Test
    void abandonneLaPlusAncienneAuDelaDuMaximum() {
        String premier = autorisations.demander(null);
        String deuxieme = autorisations.demander(null);
        for (int i = 2; i <= AutorisationsFacebook.MAX; i++) autorisations.demander(null);
        assertThat(autorisations.retirer(premier)).isNull();
        assertThat(autorisations.retirer(deuxieme)).isNotNull();
    }

    @ParameterizedTest
    @CsvSource({"abc,http://localhost:5173/r,https://www.facebook.com", "1,http://exemple.test/r,https://www.facebook.com",
            "1,http://localhost.exemple.test/r,https://www.facebook.com", "1,https://exemple.test/r?a=b,https://www.facebook.com",
            "1,http://localhost:5173/r,https://www.facebook.com.exemple.test"})
    void refuseUneConfigurationInattendue(String id, String retour, String serveur) {
        assertThatThrownBy(() -> new ApplicationMeta(id, "s", retour, serveur, "v27.0")).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void demandeLIdentifiantEtLaCle() {
        String retour = "http://localhost:5173/vinany/facebook/retour";
        assertThat(new ApplicationMeta("1", "", retour, "https://www.facebook.com", "v27.0").estConfiguree()).isFalse();
        assertThat(new ApplicationMeta("1", "s", retour, "https://www.facebook.com", "v27.0").estConfiguree()).isTrue();
    }
}
