package org.example.vinany.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.UUID;

@Schema(description = "Demande de consentement Facebook")
public record AutorisationFacebookRequest(
        @Schema(description = "Identifiant interne de la page à reconnecter, absent pour un ajout")
        UUID aReconnecter) {
}
