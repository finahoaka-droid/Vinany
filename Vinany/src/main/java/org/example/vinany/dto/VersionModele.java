package org.example.vinany.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import org.example.vinany.models.ModelesClassificationFacebook;

import java.time.LocalDateTime;
import java.util.UUID;

@Schema(description = "Version d'un modèle : ce qui permet de la choisir, puis de savoir laquelle a servi")
public record VersionModele(
        @Schema(description = "Identifiant à transmettre dans modelesParCible", example = "42") Integer id,
        @Schema(description = "Entraînement qui a produit ce modèle") UUID entrainementId,
        @Schema(description = "Cible prédite", example = "reactions_classe") String cible,
        @Schema(description = "Nom du modèle, modifiable") String nom,
        @Schema(description = "Date de l'entraînement") LocalDateTime date,
        @Schema(description = "Code de l'algorithme", example = "RANDOM_FOREST") String algorithmeCode,
        @Schema(description = "Verdict de fiabilité : FIABLE, NON_FIABLE ou INSUFFISANT", example = "FIABLE") String verdict,
        @Schema(description = "Publications utilisées pour l'entraînement", example = "1545") Integer nbPublications,
        @Schema(description = "Version de l'encodage, absente pour un ancien modèle", example = "1") String versionEncodeur,
        @Schema(description = "COMPATIBLE, INCOMPATIBLE ou NON_VERIFIE", example = "COMPATIBLE") String compatibilite
) {

    @JsonProperty
    @Schema(description = "Nom de l'algorithme", example = "Random Forest")
    public String algorithme() {
        if (algorithmeCode == null) return null;
        return switch (algorithmeCode) {
            case "J48_CONTRAINT" -> "J48 contraint";
            case "RANDOM_FOREST" -> "Random Forest";
            default -> algorithmeCode;
        };
    }

    /** Même version, signalée comme inutilisable. */
    public VersionModele incompatible() {
        return new VersionModele(id, entrainementId, cible, nom, date, algorithmeCode, verdict, nbPublications,
                versionEncodeur, ModelesClassificationFacebook.INCOMPATIBLE);
    }

    @JsonProperty
    @Schema(description = "Faux si ce modèle ne peut plus prédire. Il reste consultable.")
    public boolean utilisable() {
        return !ModelesClassificationFacebook.INCOMPATIBLE.equals(compatibilite);
    }
}
