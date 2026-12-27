package org.example.vinany.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Jeton CSRF à renvoyer dans l'en-tête indiqué, sur chaque écriture")
public record JetonCsrf(
        @Schema(description = "Nom de l'en-tête", example = "X-CSRF-TOKEN")
        String enTete,

        @Schema(description = "Valeur à garder en mémoire, valable pour la session en cours")
        String jeton) {
}
