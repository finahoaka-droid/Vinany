package org.example.vinany.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.OffsetDateTime;
import java.util.List;

@Schema(description = "État du jeton d'une page enregistrée. Le jeton lui-même n'est jamais renvoyé.")
public record AccesInfo(
        @Schema(description = "Code de l'état", example = "PARTIEL")
        String etatCode,

        @Schema(description = "Libellé de l'état", example = "Diagnostic partiel")
        String etatLibelle,

        @Schema(description = "Dernière réponse de Meta sur ce jeton")
        OffsetDateTime dateControle,

        @Schema(description = "Échéance annoncée par Meta, absente si elle n'est pas connue")
        OffsetDateTime dateExpiration,

        @Schema(description = "Date à laquelle Meta arrête l'accès aux données, même si le jeton n'expire pas")
        OffsetDateTime dateFinDonnees,

        @Schema(description = "Émission du jeton, si Meta l'indique")
        OffsetDateTime dateEmission,

        @Schema(description = "Identifiant de l'application Meta émettrice. Absent si Meta n'a pas permis le diagnostic : "
                + "les droits et les échéances sont alors inconnus", example = "111111111111")
        String application,

        @Schema(description = "Droits relevés, vide sans diagnostic")
        List<PermissionInfo> permissions) {
}
