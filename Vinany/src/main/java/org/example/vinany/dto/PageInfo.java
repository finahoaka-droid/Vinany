package org.example.vinany.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.OffsetDateTime;
import java.util.UUID;

@Schema(description = "Page Facebook rattachée au compte connecté, sans aucun secret")
public record PageInfo(
        @Schema(description = "Identifiant interne, à transmettre dans X-Vinany-Rattachement")
        UUID id,

        @Schema(description = "Identifiant Facebook de la page", example = "222222222222")
        String fbPageId,

        @Schema(description = "Nom donné par Meta", example = "Ma page")
        String nomOfficiel,

        @Schema(description = "Nom choisi par l'utilisateur, visible de lui seul", example = "Boutique")
        String alias,

        @Schema(description = "ENREGISTREE si le jeton est conservé, sinon NON_ENREGISTREE", example = "ENREGISTREE")
        String typeCode,

        @Schema(description = "Libellé du type", example = "Enregistrée")
        String typeLibelle,

        @Schema(description = "Date d'ajout dans Vinany")
        OffsetDateTime dateCreation,

        @Schema(description = "Dernière sélection de la page")
        OffsetDateTime dateDerniereUtilisation,

        @Schema(description = "Publications collectées", example = "120")
        long nbPublications,

        @Schema(description = "Modèles entraînés", example = "3")
        long nbModeles,

        @Schema(description = "État du jeton, absent pour une page non enregistrée")
        AccesInfo acces) {
}
