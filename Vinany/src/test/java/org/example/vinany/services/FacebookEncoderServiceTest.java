package org.example.vinany.services;

import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FacebookEncoderServiceTest {

    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ssZ");
    private static final ZoneId MADAGASCAR = ZoneId.of("Indian/Antananarivo");

    private static ZonedDateTime local(String createdTime) {
        return FacebookEncoderService.enHeureLocale(OffsetDateTime.parse(createdTime, DT_FMT), MADAGASCAR);
    }

    @Test
    void heureEtJourSontDecalesDeTroisHeures() {
        ZonedDateTime l = local("2026-12-07T06:00:00+0000"); // lundi 06:00 UTC
        assertEquals(9, l.getHour());
        assertEquals(DayOfWeek.MONDAY, l.getDayOfWeek());
    }

    @Test
    void unPostDeFinDeSoireeUtcChangeDeJour() {
        // dimanche 22:30 UTC = lundi 01:30 à Madagascar : le jour doit changer, pas seulement l'heure
        ZonedDateTime l = local("2026-12-06T22:30:00+0000");
        assertEquals(1, l.getHour());
        assertEquals(DayOfWeek.MONDAY, l.getDayOfWeek());
        assertEquals(7, l.getDayOfMonth());
    }

    @Test
    void unDecalageDifferentDeUtcEstAussiRamene() {
        ZonedDateTime l = local("2026-12-07T10:00:00+0200");
        assertEquals(11, l.getHour());
    }
}
