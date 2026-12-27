package org.example.vinany.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;

import java.util.Locale;

@Getter
@Schema(description = "Création d'un compte Vinany")
public class InscriptionRequest {

    @Schema(description = "3 à 50 caractères : lettres sans accent, chiffres, point, tiret ou tiret bas", example = "alice")
    @NotBlank(message = "L'identifiant est obligatoire")
    @Pattern(regexp = "[a-z0-9][a-z0-9._-]{2,49}",
            message = "L'identifiant compte 3 à 50 caractères : lettres sans accent, chiffres, point, tiret ou tiret bas")
    private String identifiant;

    @Schema(description = "12 à 128 caractères", accessMode = Schema.AccessMode.WRITE_ONLY)
    @NotNull(message = "Le mot de passe est obligatoire")
    @Size(min = 12, max = 128, message = "Le mot de passe compte entre 12 et 128 caractères")
    private String motDePasse;

    public void setIdentifiant(String identifiant) { this.identifiant = normaliser(identifiant); }

    public void setMotDePasse(String motDePasse) { this.motDePasse = motDePasse; }

    /** Même règle à l'inscription, à la connexion et à la réinitialisation. */
    public static String normaliser(String identifiant) {
        return identifiant == null ? null : identifiant.trim().toLowerCase(Locale.ROOT);
    }
}
