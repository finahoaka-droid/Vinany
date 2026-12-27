package org.example.vinany.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;

@Schema(description = "Nom local d'une page. Une valeur vide rétablit le nom officiel.")
public record AliasPageRequest(
        @Schema(description = "Nom visible de vous seul", example = "Boutique")
        @Size(max = 100, message = "100 caractères maximum.")
        String alias) {

    public AliasPageRequest {
        alias = alias == null || alias.isBlank() ? null : alias.trim();
    }
}
