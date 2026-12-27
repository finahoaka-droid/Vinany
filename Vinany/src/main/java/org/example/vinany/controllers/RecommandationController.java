package org.example.vinany.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.example.vinany.dto.PageActive;
import org.example.vinany.dto.RecommandationRequest;
import org.example.vinany.dto.RecommandationResultat;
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
