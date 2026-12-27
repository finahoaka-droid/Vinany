package org.example.vinany.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.example.vinany.dto.ObjectifCible;
import org.example.vinany.dto.PageActive;
import org.example.vinany.dto.RecommandationRequest;
import org.example.vinany.dto.RecommandationResultat;
import org.example.vinany.dto.RestResponse;
import org.example.vinany.services.RecommandationService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Contrôleur REST pour les recommandations et suggestions de publications Facebook.
 *
 * POST /recommandation  → mode RECOMMANDER (profils optimaux)
 *                        ou mode SUGGERER   (améliorer un brouillon)
 */
@RestController
@RequestMapping("/recommandation")
@Tag(name = "Recommandation", description = "Recommandations et suggestions de publications Facebook basées sur les modèles Weka et les données observées")
public class RecommandationController {

    private final RecommandationService recommandationService;

    public RecommandationController(RecommandationService recommandationService) {
        this.recommandationService = recommandationService;
    }

    @Operation(
        summary = "Lister les classes disponibles par variable cible",
        description = "Retourne les classes extraites des derniers modèles entraînés (reactions_classe, commentaires_classe, vues_classe)."
    )
    @GetMapping("/classes")
    public ResponseEntity<java.util.Map<String, java.util.List<String>>> getClasses(
            @Parameter(hidden = true) @RequestAttribute(PageActive.ATTRIBUT) PageActive page) {
        return ResponseEntity.ok(recommandationService.getClassesDisponibles(page.id()));
    }

    @Operation(
        summary = "Décrire le contenu de chaque classe",
        description = "Pour chaque cible, la tranche de valeurs de chaque classe d'après le dernier modèle entraîné "
                + "(ex. faible = 0 à 16 réactions)."
    )
    @GetMapping("/classes/descriptions")
    public ResponseEntity<java.util.Map<String, java.util.Map<String, String>>> getDescriptionsClasses(
            @Parameter(hidden = true) @RequestAttribute(PageActive.ATTRIBUT) PageActive page) {
        return ResponseEntity.ok(recommandationService.getDescriptionsClasses(page.id()));
    }

    @Operation(
        summary = "Lister les objectifs et leurs modèles",
        description = "Pour chaque cible, les classes, leur tranche et le dernier modèle de la page. Transmettre ces "
                + "identifiants dans modelesParCible pour que le calcul utilise les mêmes modèles que l'affichage."
    )
    @ApiResponse(responseCode = "200", description = "Objectifs par cible, sans modèle si la page n'est pas entraînée")
    @GetMapping("/objectifs")
    public ResponseEntity<java.util.Map<String, ObjectifCible>> getObjectifs(
            @Parameter(hidden = true) @RequestAttribute(PageActive.ATTRIBUT) PageActive page) {
        return ResponseEntity.ok(recommandationService.getObjectifs(page.id()));
    }

    @Operation(
        summary = "Recommander ou suggérer des publications optimales",
        description = """
            Deux modes disponibles :
            
            **RECOMMANDER** : fournit les profils de publication observés qui maximisent
            les classes cibles choisies (ex. réactions=eleve, commentaires=eleve).
            
            **SUGGERER** : part d'un brouillon de publication et propose des modifications
            concrètes pour rapprocher la publication de l'objectif de classes.
            
            Dans les deux cas, une analyse statistique empirique (taux observés par groupe
            de posts avec intervalles de confiance de Wilson à 95 %) est fournie.
            """
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Conseils calculés, ou champ 'erreur' renseigné"),
        @ApiResponse(responseCode = "404", description = "Un des modèles affichés n'existe plus : recharger les objectifs",
            content = @Content(schema = @Schema(implementation = RestResponse.class))),
        @ApiResponse(responseCode = "422", description = "Modèle incompatible ou prévu pour une autre cible",
            content = @Content(schema = @Schema(implementation = RestResponse.class)))
    })
    @PostMapping
    public ResponseEntity<RecommandationResultat> recommander(
            @Parameter(hidden = true) @RequestAttribute(PageActive.ATTRIBUT) PageActive page,
            @RequestBody RecommandationRequest request) {
        RecommandationResultat resultat = recommandationService.recommander(page.id(), request);
        return ResponseEntity.ok(resultat);
    }

    @Operation(summary = "Alias mode RECOMMANDER", description = "Raccourci pour POST /recommandation avec mode=RECOMMANDER")
    @PostMapping("/recommander")
    public ResponseEntity<RecommandationResultat> recommanderExplicite(
            @Parameter(hidden = true) @RequestAttribute(PageActive.ATTRIBUT) PageActive page,
            @RequestBody RecommandationRequest request) {
        if (request != null) request.setMode(RecommandationRequest.Mode.RECOMMANDER);
        return recommander(page, request);
    }

    @Operation(summary = "Alias mode SUGGERER", description = "Raccourci pour POST /recommandation avec mode=SUGGERER")
    @PostMapping("/suggerer")
    public ResponseEntity<RecommandationResultat> suggerer(
            @Parameter(hidden = true) @RequestAttribute(PageActive.ATTRIBUT) PageActive page,
            @RequestBody RecommandationRequest request) {
        if (request != null) request.setMode(RecommandationRequest.Mode.SUGGERER);
        return recommander(page, request);
    }
}
