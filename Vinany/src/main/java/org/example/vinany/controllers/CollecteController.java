package org.example.vinany.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.example.vinany.dto.CollecteProgression;
import org.example.vinany.dto.CollecteRequest;
import org.example.vinany.dto.CollecteResultat;
import org.example.vinany.services.CollecteProgressService;
import org.example.vinany.services.CollecteService;
import org.example.vinany.services.FacebookGraphApiService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * Contrôleur REST pour la gestion et le suivi de la collecte Facebook.
 *
 * GET  /collecte/test-connexion  → vérifie la validité du token
 * POST /collecte/lancer          → lance la collecte de manière synchrone
 * POST /collecte/lancer-async    → lance la collecte en tâche de fond (recommandé pour le web)
 * GET  /collecte/progression     → consulte la progression en temps réel (ex: 24/100 publications)
 * POST /collecte/reinitialiser   → réinitialise l'état de la progression
 */
@RestController
@RequestMapping("/collecte")
@Tag(name = "Collecte Facebook", description = "Endpoints de collecte et suivi en temps réel des publications Facebook")
public class CollecteController {

    private final CollecteService         collecteService;
    private final FacebookGraphApiService graphApi;
    private final CollecteProgressService progressService;

    public CollecteController(CollecteService collecteService,
                              FacebookGraphApiService graphApi,
                              CollecteProgressService progressService) {
        this.collecteService = collecteService;
        this.graphApi        = graphApi;
        this.progressService = progressService;
    }

    /**
     * Diagnostic rapide : vérifie que le token Facebook est valide.
     */
    @Operation(summary = "Vérifier la connexion Facebook Graph API")
    @GetMapping("/test-connexion")
    public ResponseEntity<Map<String, Object>> testConnexion() {
        return ResponseEntity.ok(graphApi.testConnexion());
    }

    /**
     * Lance la collecte de façon synchrone.
     */
    @Operation(summary = "Lancer la collecte Facebook (synchrone)")
    @PostMapping("/lancer")
    public ResponseEntity<CollecteResultat> lancer(@Valid @RequestBody CollecteRequest request) {
        CollecteResultat resultat = collecteService.lancer(request);
        return ResponseEntity.ok(resultat);
    }

    /**
     * Lance la collecte de façon asynchrone (non-bloquante).
     * Le frontend peut ensuite poller /collecte/progression pour afficher l'avancement.
     */
    @Operation(summary = "Lancer la collecte Facebook (asynchrone avec suivi en continu)")
    @PostMapping("/lancer-async")
    public ResponseEntity<CollecteProgression> lancerAsync(@Valid @RequestBody CollecteRequest request) {
        collecteService.lancerAsync(request);
        return ResponseEntity.ok(progressService.getProgression());
    }

    /**
     * Retourne l'état d'avancement de la collecte en temps réel.
     * Ex: { total: 100, actuel: 24, pourcentage: 24.0, etape: "TRAITEMENT_POSTS", ... }
     */
    @Operation(
        summary = "Consulter la progression de la collecte en temps réel",
        description = "Retourne l'état courant avec le nombre de publications traitées (ex: 24/100) et le pourcentage"
    )
    @ApiResponse(
        responseCode = "200",
        description = "Progression courante de la collecte",
        content = @Content(mediaType = "application/json", schema = @Schema(implementation = CollecteProgression.class))
    )
    @GetMapping("/progression")
    public ResponseEntity<CollecteProgression> getProgression() {
        return ResponseEntity.ok(progressService.getProgression());
    }

    /**
     * Réinitialise l'état de progression.
     */
    @Operation(summary = "Réinitialiser l'état de progression")
    @PostMapping("/reinitialiser")
    public ResponseEntity<CollecteProgression> reinitialiser() {
        progressService.reinitialiser();
        return ResponseEntity.ok(progressService.getProgression());
    }
}
