package org.example.vinany.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Schema(description = "Page à enregistrer avec son jeton")
public record AjoutPageRequest(
        @Schema(description = "Identifiant Facebook de la page", example = "222222222222")
        @NotBlank(message = "L'identifiant de la page est obligatoire.")
        @Pattern(regexp = "\\d{5,30}", message = "L'identifiant de la page ne contient que des chiffres.")
        String pageId,

        @Schema(description = "Jeton d'accès de la page", accessMode = Schema.AccessMode.WRITE_ONLY)
        @NotBlank(message = "Le jeton de la page est obligatoire.")
        @Size(max = 4096, message = "Ce jeton est trop long.")
        String accessToken) {

    public AjoutPageRequest {
        pageId = pageId == null ? null : pageId.trim();
        accessToken = accessToken == null ? null : accessToken.trim();
    }

    /** Le jeton ne doit pas apparaître dans un journal. */
    @Override
    public String toString() {
        return "AjoutPageRequest[" + pageId + "]";
    }
}
