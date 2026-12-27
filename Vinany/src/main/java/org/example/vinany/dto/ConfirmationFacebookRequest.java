package org.example.vinany.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

@Schema(description = "Pages à enregistrer parmi celles accordées dans Facebook")
public record ConfirmationFacebookRequest(
        @Schema(description = "Identifiants Facebook des pages", example = "[\"222222222222\"]")
        @NotEmpty(message = "Choisissez au moins une page.")
        @Size(max = 50, message = "Choisissez au plus 50 pages à la fois.")
        List<@NotBlank(message = "Un identifiant de page est vide.") String> pages) {
}
