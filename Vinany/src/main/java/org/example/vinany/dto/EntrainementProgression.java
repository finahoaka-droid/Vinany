package org.example.vinany.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.OffsetDateTime;
import java.util.UUID;

@Schema(description = "État d'un entraînement de la page")
public record EntrainementProgression(
        @Schema(description = "Tâche décrite, absente si la page n'a jamais été entraînée") UUID executionId,
        @Schema(description = "EN_ATTENTE, EN_COURS, TERMINE, PARTIEL ou ERREUR", example = "EN_COURS") String etat,
        @Schema(description = "Vrai tant que la tâche n'est pas finie") boolean enCours,
        @Schema(description = "Cibles déjà évaluées", example = "1") int actuel,
        @Schema(description = "Cibles à évaluer", example = "3") int total,
        @Schema(description = "Texte à afficher") String message,
        @Schema(description = "Date de la demande") OffsetDateTime dateCreation,
        @Schema(description = "Date de fin") OffsetDateTime dateFin,
        @Schema(description = "Rapport, une fois l'entraînement fini") EntrainementResultat resultat,
        @Schema(description = "Cause de l'échec") String erreur
) {

    public static EntrainementProgression aucune() {
        return new EntrainementProgression(null, null, false, 0, 0, "Aucun entraînement lancé sur cette page.",
                null, null, null, null);
    }
}
