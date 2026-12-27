package org.example.vinany.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.example.vinany.dto.EntrainementProgression;
import org.example.vinany.dto.EntrainementResultat;
import org.example.vinany.dto.PageActive;
import org.example.vinany.dto.RestResponse;
import org.example.vinany.services.WekaEntrainementService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Contrôleur REST pour déclencher l'entraînement des modèles Weka.
 *
 * <pre>
 * POST /entrainement/lancer
 *   → Lit les publications encodées de la page active
 *   → Évalue chaque cible par validation croisée répétée
 *   → Entraîne le meilleur candidat (J48 / Random Forest)
 *   → Stocke les modèles dans modeles_classification_facebook (PostgreSQL)
 *   → Retourne le rapport complet au format JSON
 * </pre>
 */
@RestController
@RequestMapping("/entrainement")
@Tag(
    name = "Entraînement Weka",
    description = "Déclenchement de l'entraînement des modèles de classification Facebook"
)
public class EntrainementController {

    private final WekaEntrainementService entrainementService;

    public EntrainementController(WekaEntrainementService entrainementService) {
        this.entrainementService = entrainementService;
    }

    /**
     * Lance le pipeline d'entraînement complet.
     *
     * <p>L'opération peut prendre plusieurs secondes (validation croisée répétée 5-plis × 10).
     * En cas d'erreur globale (aucune publication collectée), le champ {@code erreur} du JSON
     * est renseigné ; en cas d'erreur partielle sur une cible, c'est le champ
     * {@code cibles[].resume} qui porte le message d'erreur avec le verdict {@code ERREUR}.</p>
     *
     * @return 200 OK avec {@link EntrainementResultat} ; le champ {@code erreur} signale
     *         un échec global si présent.
     */
    @Operation(
        summary = "Lancer l'entraînement des modèles Weka",
        description = """
            Lit les publications encodées de la page active,
            évalue chaque modèle candidat (J48 contraint, Random Forest) par validation
            croisée stratifiée répétée (5 plis × 10 répétitions), compare à la classe
            majoritaire, sélectionne le meilleur, l'entraîne sur toutes les données et
            le stocke dans la table modeles_classification_facebook.

            Retourne pour chaque variable cible (reactions_classe, commentaires_classe,
            vues_classe) : le verdict FIABLE / NON_FIABLE / INSUFFISANT, l'accuracy,
            la baseline, le nombre d'instances et un indicateur de stockage en base.
            """
    )
    @ApiResponses({
        @ApiResponse(
            responseCode = "200",
            description = "Pipeline exécuté — vérifier le champ 'erreur' pour un échec global "
                        + "et 'cibles[].verdict' pour un échec par cible",
            content = @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = EntrainementResultat.class)
            )
        ),
        @ApiResponse(responseCode = "409", description = "Tâche déjà active sur cette page",
            content = @Content(schema = @Schema(implementation = RestResponse.class)))
    })
    @PostMapping("/lancer")
    public ResponseEntity<EntrainementResultat> lancer(
            @Parameter(hidden = true) @RequestAttribute(PageActive.ATTRIBUT) PageActive page) {
        EntrainementResultat resultat = entrainementService.lancer(page.id());
        return ResponseEntity.ok(resultat);
    }

    @Operation(
        summary = "Lancer l'entraînement en tâche de fond",
        description = "Même calcul que /entrainement/lancer, sans attendre la fin. Suivre l'état avec /entrainement/progression."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "202", description = "Tâche acceptée, avec son identifiant"),
        @ApiResponse(responseCode = "409", description = "Tâche déjà active sur cette page",
            content = @Content(schema = @Schema(implementation = RestResponse.class)))
    })
    @PostMapping("/lancer-async")
    public ResponseEntity<EntrainementProgression> lancerAsync(
            @Parameter(hidden = true) @RequestAttribute(PageActive.ATTRIBUT) PageActive page) {
        return ResponseEntity.accepted().body(entrainementService.lancerAsync(page.id()));
    }

    @Operation(summary = "Suivre le dernier entraînement de la page",
        description = "État, cibles évaluées, puis rapport ou cause de l'échec.")
    @ApiResponse(responseCode = "200", description = "État du dernier entraînement, vide si la page n'en a pas")
    @GetMapping("/progression")
    public ResponseEntity<EntrainementProgression> getProgression(
            @Parameter(hidden = true) @RequestAttribute(PageActive.ATTRIBUT) PageActive page) {
        return ResponseEntity.ok(entrainementService.progression(page.id()));
    }

    @Operation(summary = "Lister les derniers entraînements de la page",
        description = "Vingt entraînements finis au plus, échecs compris, du plus récent au plus ancien.")
    @ApiResponse(responseCode = "200", description = "Entraînements avec leur rapport")
    @GetMapping("/historique")
    public ResponseEntity<List<EntrainementProgression>> getHistorique(
            @Parameter(hidden = true) @RequestAttribute(PageActive.ATTRIBUT) PageActive page) {
        return ResponseEntity.ok(entrainementService.historique(page.id()));
    }

    /**
     * Récupère le dernier résultat d'entraînement de la page active.
     */
    @Operation(summary = "Obtenir le dernier rapport d'entraînement Weka")
    @GetMapping("/dernier-resultat")
    public ResponseEntity<EntrainementResultat> getDernierResultat(
            @Parameter(hidden = true) @RequestAttribute(PageActive.ATTRIBUT) PageActive page) {
        EntrainementResultat resultat = entrainementService.getDernierResultat(page.id());
        return ResponseEntity.ok(resultat);
    }
}
