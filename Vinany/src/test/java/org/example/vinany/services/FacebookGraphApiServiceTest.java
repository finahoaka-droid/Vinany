package org.example.vinany.services;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class FacebookGraphApiServiceTest {

    @Test
    void lesVuesPayantesSontSepareesDesAutres() {
        Map<String, Object> reponse = Map.of("data", List.of(Map.of("name", "post_media_view", "values", List.of(
                Map.of("value", 900.0, "is_from_ads", "0"), Map.of("value", 40.0, "is_from_ads", "1")))));
        assertEquals(40.0, FacebookGraphApiService.lireVuesSponsorisees(reponse));
        assertNull(FacebookGraphApiService.lireVuesSponsorisees(Map.of("error", Map.of("message", "refus"))));
    }
}
