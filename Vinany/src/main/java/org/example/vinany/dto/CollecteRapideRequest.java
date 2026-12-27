package org.example.vinany.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Schema(description = "Collecte lancée avec un jeton saisi, conservé seulement si l'utilisateur le demande")
public record CollecteRapideRequest(
        @Schema(description = "Identifiant Facebook de la page", example = "222222222222")
        @NotBlank(message = "L'identifiant de la page est obligatoire.")
        @Pattern(regexp = "\\d{5,30}", message = "L'identifiant de la page ne contient que des chiffres.")
        String pageId,

        @Schema(description = "Jeton d'accès de la page", accessMode = Schema.AccessMode.WRITE_ONLY)
        @NotBlank(message = "Le jeton de la page est obligatoire.")
        @Size(max = 4096, message = "Ce jeton est trop long.")
        String accessToken,

        @Schema(description = "Premier jour de la période", example = "2026-01-01")
        @NotBlank(message = "La date de début est obligatoire")
        @Pattern(regexp = "\\d{4}-\\d{2}-\\d{2}", message = "Format attendu : yyyy-MM-dd")
        String since,

        @Schema(description = "Dernier jour de la période", example = "2026-06-30")
        @NotBlank(message = "La date de fin est obligatoire")
        @Pattern(regexp = "\\d{4}-\\d{2}-\\d{2}", message = "Format attendu : yyyy-MM-dd")
        String until,

        @Schema(description = "Vrai pour chiffrer et conserver le jeton. Sinon il est oublié à la fin de la collecte.")
        boolean enregistrer) {

    public CollecteRapideRequest {
        pageId = pageId == null ? null : pageId.trim();
        accessToken = accessToken == null ? null : accessToken.trim();
    }

    /** Le jeton ne doit pas apparaître dans un journal. */
    @Override
    public String toString() {
        return "CollecteRapideRequest[" + pageId + "]";
    }
}
