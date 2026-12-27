package org.example.vinany.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Nouveau nom d'un modèle. Ses autres valeurs viennent de l'entraînement et ne changent pas.")
public record RenommageModeleRequest(
        @Schema(description = "Nom affiché", example = "Réactions, janvier 2026")
        @NotBlank(message = "Le nom du modèle est obligatoire.")
        @Size(max = 255, message = "Le nom du modèle est trop long.")
        String nomModele) {
}
