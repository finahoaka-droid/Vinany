package org.example.vinany.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Droit demandé à Meta pour lire une page")
public record PermissionInfo(
        @Schema(description = "Code de Meta", example = "read_insights")
        String code,

        @Schema(description = "Libellé", example = "Lecture des statistiques")
        String libelle,

        @Schema(description = "Accordé pour cette page")
        boolean accordee) {
}
