package org.example.vinany.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Schema(description = "Publications récentes, estimations figées et résultats réels")
public record SuiviResultat(
        @Schema(description = "Un relevé est en cours") boolean enCours,
        @Schema(description = "Fin du dernier relevé depuis le démarrage du serveur (UTC)") LocalDateTime dernierReleve,
        @Schema(description = "Raison de l'échec ou des limites du dernier relevé (null sinon)") String avertissement,
        @Schema(description = "Moments d'estimation pour lesquels un modèle existe, par cible",
                example = "{\"commentaires_classe\":[0,3,24]}") Map<String, List<Integer>> moments,
        @Schema(description = "Réussite des estimations faites avant de connaître le résultat") List<Bilan> bilan,
        List<Publication> publications) {

    @Schema(description = "Réussite des estimations d'une cible à un moment donné")
    public record Bilan(
            @Schema(example = "commentaires_classe") String cible,
            @Schema(description = "Heures après la publication, 0 : avant publication", example = "24") int momentHeures,
            int nombre,
            int justes) {
    }

    @Schema(description = "Publication suivie")
    public record Publication(
            String fbPostId,
            @Schema(description = "Date de publication (UTC)") LocalDateTime datePublication,
            @Schema(example = "photo") String typePost,
            @Schema(description = "Début du texte") String extrait,
            List<Cible> cibles) {
    }

    @Schema(description = "Estimations et résultat d'une cible")
    public record Cible(
            @Schema(example = "commentaires_classe") String cible,
            List<Estimation> estimations,
            @Schema(description = "Valeur réelle, connue après la collecte (null avant)") Double valeurReelle,
            @Schema(description = "Classe réelle selon les bornes de la dernière estimation", example = "eleve")
            String classeReelle) {
    }

    @Schema(description = "Estimation figée")
    public record Estimation(
            int momentHeures,
            @Schema(example = "moyen") String classe,
            @Schema(example = "52 à 169 réactions") String tranche,
            @Schema(description = "Probabilité de la classe (en %)", example = "61.2") double probabilite,
            @Schema(example = "A_CONFIRMER") String fiabilite,
            @Schema(description = "Calculée quand le résultat était déjà stabilisé : exclue du bilan") boolean tardive,
            @Schema(description = "L'estimation était juste (null si le résultat est inconnu)") Boolean juste) {
    }
}
