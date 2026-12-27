package org.example.vinany.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Nouveau jeton d'une page déjà rattachée")
public record JetonPageRequest(
        @Schema(description = "Jeton d'accès de la page", accessMode = Schema.AccessMode.WRITE_ONLY)
        @NotBlank(message = "Le jeton de la page est obligatoire.")
        @Size(max = 4096, message = "Ce jeton est trop long.")
        String accessToken) {

    public JetonPageRequest {
        accessToken = accessToken == null ? null : accessToken.trim();
    }

    /** Le jeton ne doit pas apparaître dans un journal. */
    @Override
    public String toString() {
        return "JetonPageRequest[]";
    }
}
