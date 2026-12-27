package org.example.vinany.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.Map;

/**
 * Requête pour obtenir des recommandations ou des suggestions de publication Facebook.
 *
 * Mode "recommander" : on choisit les classes voulues, on reçoit les profils observés les mieux classés.
 * Mode "suggerer"    : on part d'un brouillon de publication, on reçoit des suggestions d'amélioration.
 */
@Schema(description = "Requête de recommandation ou suggestion de publication Facebook")
public class RecommandationRequest {

    public enum Mode { RECOMMANDER, SUGGERER }

    @Schema(description = "Mode : RECOMMANDER (profils optimaux) ou SUGGERER (améliorer un brouillon)", example = "RECOMMANDER")
    private Mode mode = Mode.RECOMMANDER;

    @Schema(description = "Classes cibles voulues : reactions_classe, commentaires_classe, vues_classe -> valeur de classe", example = "{\"reactions_classe\":\"eleve\",\"commentaires_classe\":\"eleve\"}")
    private Map<String, String> cibles;

    @Schema(description = "Brouillon de publication (requis uniquement pour le mode SUGGERER)")
    private SimulationRequest brouillon;

    @Schema(description = "Modèles affichés avec les objectifs, à garder pour le calcul. Une cible absente utilise le dernier modèle de la page",
            example = "{\"reactions_classe\":42}")
    private Map<String, Integer> modelesParCible;

    public Map<String, Integer> getModelesParCible() { return modelesParCible; }
    public void setModelesParCible(Map<String, Integer> modelesParCible) { this.modelesParCible = modelesParCible; }

    public Mode getMode() { return mode; }
    public void setMode(Mode mode) { this.mode = mode; }

    public Map<String, String> getCibles() { return cibles; }
    public void setCibles(Map<String, String> cibles) { this.cibles = cibles; }

    public SimulationRequest getBrouillon() { return brouillon; }
    public void setBrouillon(SimulationRequest brouillon) { this.brouillon = brouillon; }
}
