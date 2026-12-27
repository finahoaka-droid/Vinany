package org.example.vinany.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.OffsetDateTime;

@Schema(description = "État du jeton d'une page enregistrée. Le jeton lui-même n'est jamais renvoyé.")
public record AccesInfo(
        @Schema(description = "Code de l'état", example = "PARTIEL")
        String etatCode,

        @Schema(description = "Libellé de l'état", example = "Diagnostic partiel")
        String etatLibelle,

        @Schema(description = "Dernière réponse de Meta sur ce jeton")
        OffsetDateTime dateControle,

        @Schema(description = "Échéance annoncée par Meta, absente si elle n'est pas connue")
        OffsetDateTime dateExpiration) {
}
