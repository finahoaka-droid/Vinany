package org.example.vinany.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.UUID;

@Schema(description = "Compte connecté, sans aucun secret")
public record CompteInfo(
        @Schema(description = "Identifiant interne du compte")
        UUID id,

        @Schema(description = "Identifiant de connexion", example = "alice")
        String identifiant,

        @Schema(description = "Vrai si le mot de passe provisoire doit être remplacé avant toute autre action")
        boolean motDePasseAChanger,

        @Schema(description = "Vrai si le compte a accès aux publications, aux modèles et aux traitements")
        boolean accesDonnees) {
}
