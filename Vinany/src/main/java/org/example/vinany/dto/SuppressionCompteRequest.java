package org.example.vinany.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "Confirmation de la suppression du compte")
public class SuppressionCompteRequest {

    @Schema(description = "Mot de passe actuel", accessMode = Schema.AccessMode.WRITE_ONLY)
    @NotEmpty(message = "Le mot de passe est obligatoire")
    @Size(max = 128, message = "Le mot de passe est trop long")
    private String motDePasse;
}
