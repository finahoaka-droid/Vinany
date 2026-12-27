package org.example.vinany.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "Remplacement du mot de passe")
public class ChangementMotDePasseRequest {

    @Schema(description = "Mot de passe actuel ou provisoire", accessMode = Schema.AccessMode.WRITE_ONLY)
    @NotEmpty(message = "Le mot de passe actuel est obligatoire")
    @Size(max = 128, message = "Le mot de passe actuel est trop long")
    private String ancienMotDePasse;

    @Schema(description = "12 à 128 caractères, différent de l'actuel", accessMode = Schema.AccessMode.WRITE_ONLY)
    @NotNull(message = "Le nouveau mot de passe est obligatoire")
    @Size(min = 12, max = 128, message = "Le nouveau mot de passe compte entre 12 et 128 caractères")
    private String nouveauMotDePasse;
}
