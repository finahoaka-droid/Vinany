package org.example.vinany.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.UUID;

@Schema(description = "Résultat de l'enregistrement d'une page accordée dans Facebook")
public record ResultatPageFacebook(
        @Schema(description = "Identifiant Facebook de la page", example = "222222222222")
        String fbPageId,

        @Schema(description = "Nom donné par Meta", example = "Ma page")
        String nom,

        @Schema(description = "Identifiant interne, absent en cas d'échec")
        UUID pageId,

        @Schema(description = "Code du refus, absent en cas de succès", example = "JETON_SANS_DROIT")
        String code,

        @Schema(description = "Explication du refus")
        String message) {
}
