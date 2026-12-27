package org.example.vinany.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.Getter;

@Getter
@Schema(description = "Ouverture d'une session")
public class ConnexionRequest {

    @Schema(description = "Identifiant du compte", example = "alice")
    @NotBlank(message = "L'identifiant est obligatoire")
    @Size(max = 100, message = "L'identifiant est trop long")
    private String identifiant;

    @Schema(description = "Mot de passe du compte", accessMode = Schema.AccessMode.WRITE_ONLY)
    @NotEmpty(message = "Le mot de passe est obligatoire")
    @Size(max = 128, message = "Le mot de passe est trop long")
    private String motDePasse;

    public void setIdentifiant(String identifiant) { this.identifiant = InscriptionRequest.normaliser(identifiant); }

    public void setMotDePasse(String motDePasse) { this.motDePasse = motDePasse; }
}
