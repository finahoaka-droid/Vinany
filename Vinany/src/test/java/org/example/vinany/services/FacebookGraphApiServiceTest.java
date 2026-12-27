package org.example.vinany.services;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FacebookGraphApiServiceTest {

    @ParameterizedTest
    @CsvSource({"https://graph.facebook.com,27", "https://graph.facebook.com,v27", "https://exemple.test,v27.0",
            "https://graph.facebook.com.exemple.test,v27.0", "http://graph.facebook.com,v27.0",
            "https://graph.facebook.com,v27.0/../.."})
    void refuseUneAdresseOuUneVersionInattendue(String serveur, String version) {
        assertThatThrownBy(() -> new FacebookGraphApiService(serveur, version)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void retireLeJetonDesMessages() {
        assertThat(FacebookGraphApiService.masquer("Malformed access token abc|def", "abc|def")).doesNotContain("abc|def");
        assertThat(FacebookGraphApiService.masquer("GET /me?access_token=abc%7Cdef&x=1", "abc|def"))
                .doesNotContain("abc").endsWith("&x=1");
        assertThat(FacebookGraphApiService.masquer("refus de EAAB1234567890", null)).doesNotContain("EAAB");
    }
}
