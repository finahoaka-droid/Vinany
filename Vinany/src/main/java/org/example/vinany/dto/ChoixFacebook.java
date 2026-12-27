package org.example.vinany.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;
import java.util.UUID;

@Schema(description = "Pages accordées dans Facebook, à confirmer dans Vinany. Aucun jeton n'est renvoyé.")
public record ChoixFacebook(
        @Schema(description = "Page à reconnecter, absente pour un ajout")
        UUID aReconnecter,

        @Schema(description = "Pages proposées")
        List<Page> pages,

        @Schema(description = "Droits demandés, avec la réponse donnée dans Facebook")
        List<PermissionInfo> permissions) {

    @Schema(name = "PageFacebookProposee", description = "Page accordée dans Facebook")
    public record Page(
            @Schema(description = "Identifiant Facebook de la page", example = "222222222222")
            String fbPageId,

            @Schema(description = "Nom donné par Meta", example = "Ma page")
            String nom,

            @Schema(description = "État dans ce compte : ENREGISTREE, NON_ENREGISTREE, ou absent pour une nouvelle page",
                    example = "NON_ENREGISTREE")
            String typeCode,

            @Schema(description = "Faux si le rôle de la personne ne donne pas accès aux statistiques")
            boolean analyse) {
    }
}
