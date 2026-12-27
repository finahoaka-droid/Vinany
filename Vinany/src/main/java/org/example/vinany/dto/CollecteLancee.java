package org.example.vinany.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.UUID;

@Schema(description = "Collecte acceptée. Son avancement se lit avec GET /collecte/progression sur cette page.")
public record CollecteLancee(
        @Schema(description = "Page à transmettre dans X-Vinany-Rattachement") UUID rattachementId,
        @Schema(description = "Identifiant de la tâche") UUID executionId) {
}
