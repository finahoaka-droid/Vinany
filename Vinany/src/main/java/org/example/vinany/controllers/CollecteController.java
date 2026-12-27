package org.example.vinany.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.example.vinany.dto.CollecteProgression;
import org.example.vinany.dto.CollecteRequest;
import org.example.vinany.dto.CollecteResultat;
import org.example.vinany.dto.PageActive;
import org.example.vinany.dto.RestResponse;
import org.example.vinany.services.CollecteProgressService;
import org.example.vinany.services.CollecteService;
import org.example.vinany.services.FacebookGraphApiService;
import org.example.vinany.services.interfaces.PageService;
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
    private final PageService             pages;

    public CollecteController(CollecteService collecteService,
                              FacebookGraphApiService graphApi,
                              CollecteProgressService progressService,
                              PageService pages) {
        this.collecteService = collecteService;
        this.graphApi        = graphApi;
        this.progressService = progressService;
        this.pages           = pages;
    }

    /**
     * Diagnostic rapide : vérifie que le token Facebook est valide.
     */
    @Operation(summary = "Vérifier la connexion Facebook Graph API")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Identité renvoyée par Meta, ou erreur dans le champ error"),
        @ApiResponse(responseCode = "409", description = "Jeton enregistré illisible",
            content = @Content(schema = @Schema(implementation = RestResponse.class))),
        @ApiResponse(responseCode = "422", description = "Page sans jeton enregistré",
            content = @Content(schema = @Schema(implementation = RestResponse.class)))
    })
    @GetMapping("/test-connexion")
    public ResponseEntity<Map<String, Object>> testConnexion(
            @Parameter(hidden = true) @RequestAttribute(PageActive.ATTRIBUT) PageActive page) {
        return ResponseEntity.ok(graphApi.testConnexion(pages.acces(page)));
    }

    /**
     * Lance la collecte de façon synchrone.
     */
    @Operation(summary = "Lancer la collecte Facebook (synchrone)")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Bilan de la collecte, erreurApi décrit un refus de Meta"),
        @ApiResponse(responseCode = "409", description = "Jeton enregistré illisible",
            content = @Content(schema = @Schema(implementation = RestResponse.class))),
        @ApiResponse(responseCode = "422", description = "Page sans jeton enregistré",
            content = @Content(schema = @Schema(implementation = RestResponse.class)))
    })
    @PostMapping("/lancer")
    public ResponseEntity<CollecteResultat> lancer(
            @Parameter(hidden = true) @RequestAttribute(PageActive.ATTRIBUT) PageActive page,
            @Valid @RequestBody CollecteRequest request) {
        CollecteResultat resultat = collecteService.lancer(request, page, pages.acces(page));
        return ResponseEntity.ok(resultat);
    }

    /**
     * Lance la collecte de façon asynchrone (non-bloquante).
     * Le frontend peut ensuite poller /collecte/progression pour afficher l'avancement.
     */
    @Operation(summary = "Lancer la collecte Facebook (asynchrone avec suivi en continu)")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Collecte lancée"),
        @ApiResponse(responseCode = "409", description = "Jeton enregistré illisible",
            content = @Content(schema = @Schema(implementation = RestResponse.class))),
        @ApiResponse(responseCode = "422", description = "Page sans jeton enregistré",
            content = @Content(schema = @Schema(implementation = RestResponse.class)))
    })
    @PostMapping("/lancer-async")
    public ResponseEntity<CollecteProgression> lancerAsync(
            @Parameter(hidden = true) @RequestAttribute(PageActive.ATTRIBUT) PageActive page,
            @Valid @RequestBody CollecteRequest request) {
        collecteService.lancerAsync(request, page, pages.acces(page));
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
