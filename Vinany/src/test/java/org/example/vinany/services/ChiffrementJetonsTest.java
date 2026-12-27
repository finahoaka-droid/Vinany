package org.example.vinany.services;

import org.example.vinany.exception.CompteException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ChiffrementJetonsTest {

    private static final String CLE_1 = cle(1);
    private static final String CLE_2 = cle(2);
    private static final UUID PAGE = UUID.randomUUID();

    private final ChiffrementJetons chiffrement = new ChiffrementJetons("un", "un:" + CLE_1);

    private static String cle(int octet) {
        byte[] b = new byte[32];
        b[0] = (byte) octet;
        return Base64.getEncoder().encodeToString(b);
    }

    @Test
    void relitCeQuIlAChiffre() {
        ChiffrementJetons.JetonChiffre c = chiffrement.chiffrer("EAAjeton", PAGE);
        assertThat(new String(c.contenu(), StandardCharsets.ISO_8859_1)).doesNotContain("EAAjeton");
        assertThat(chiffrement.dechiffrer(c, PAGE)).isEqualTo("EAAjeton");
        assertThat(chiffrement.chiffrer("EAAjeton", PAGE).contenu()).isNotEqualTo(c.contenu());
    }

    @Test
    void refuseUneValeurModifieeOuDeplacee() {
        ChiffrementJetons.JetonChiffre c = chiffrement.chiffrer("EAAjeton", PAGE);
        illisible(() -> chiffrement.dechiffrer(c, UUID.randomUUID()));
        illisible(() -> new ChiffrementJetons("un", "un:" + CLE_2).dechiffrer(c, PAGE));
        illisible(() -> new ChiffrementJetons("deux", "deux:" + CLE_1).dechiffrer(c, PAGE));
        c.contenu()[0] ^= 1;
        illisible(() -> chiffrement.dechiffrer(c, PAGE));
    }

    private static void illisible(org.assertj.core.api.ThrowableAssert.ThrowingCallable appel) {
        assertThatThrownBy(appel).isInstanceOfSatisfying(CompteException.class,
                e -> assertThat(e.getCode()).isEqualTo("JETON_ILLISIBLE"));
    }

    @Test
    void relitUneAncienneCle() {
        ChiffrementJetons.JetonChiffre c = chiffrement.chiffrer("EAAjeton", PAGE);
        ChiffrementJetons suivant = new ChiffrementJetons("deux", "deux:" + CLE_2 + ", un:" + CLE_1);
        assertThat(suivant.dechiffrer(c, PAGE)).isEqualTo("EAAjeton");
        assertThat(suivant.chiffrer("EAAjeton", PAGE).versionCle()).isEqualTo("deux");
    }

    @Test
    void refuseDEnregistrerSansCle() {
        ChiffrementJetons vide = new ChiffrementJetons("", "");
        assertThat(vide.estDisponible()).isFalse();
        assertThatThrownBy(() -> vide.chiffrer("EAAjeton", PAGE)).isInstanceOfSatisfying(CompteException.class,
                e -> assertThat(e.getCode()).isEqualTo("CHIFFREMENT_INDISPONIBLE"));
    }

    @ParameterizedTest
    @CsvSource(value = {"un|", "|un:CLE", "deux|un:CLE", "un|un:secret*", "un|un:c2VjcmV0", "un|secret", "un|un:CLE,un:CLE"},
            delimiter = '|')
    void arreteLeDemarrageSiLaConfigurationEstFausse(String active, String cles) {
        String valeur = cles == null ? "" : cles.replace("CLE", CLE_1);
        assertThatThrownBy(() -> new ChiffrementJetons(active == null ? "" : active, valeur))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageNotContaining("secret").hasMessageNotContaining(CLE_1);
    }
}
