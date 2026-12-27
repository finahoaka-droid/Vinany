package org.example.vinany.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

import org.example.vinany.dto.CompteConnecte;
import org.example.vinany.dto.RestResponse;
import org.example.vinany.services.interfaces.ColumnVisibilityService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/config/columns")
@Tag(name = "Colonnes visibles", description = "Colonnes affichées dans les listes et les fiches, réglées par compte")
public class ColumnVisibilityController {

    private final ColumnVisibilityService columnVisibilityService;

    public ColumnVisibilityController(ColumnVisibilityService columnVisibilityService) {
        this.columnVisibilityService = columnVisibilityService;
    }

    @Operation(
        summary = "Lire les colonnes visibles",
        description = "Renvoie le choix du compte connecté, sinon les valeurs par défaut."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Colonnes à afficher, liste vide sans valeur par défaut"),
        @ApiResponse(responseCode = "401", description = "Aucune session active",
            content = @Content(schema = @Schema(implementation = RestResponse.class))),
        @ApiResponse(responseCode = "404", description = "Entité ou type de vue inconnu",
            content = @Content(schema = @Schema(implementation = RestResponse.class)))
    })
    @GetMapping("/{entity}/{componentType}")
    public ResponseEntity<RestResponse<List<String>>> getVisibleFields(
            @Parameter(hidden = true) @AuthenticationPrincipal CompteConnecte compte,

            @Parameter(description = "Nom de l'entité", example = "donneesFacebookBrute")
            @PathVariable String entity,
            
            @Parameter(description = "Type de vue : list ou detail", example = "list")
            @PathVariable String componentType) {
        
        List<String> fields = columnVisibilityService.getVisibleFields(compte.id(), entity, componentType);
        
        // On enveloppe la liste dans un RestResponse pour que le frontend le reconnaisse
        RestResponse<List<String>> response = RestResponse.buildSuccessResponse(
            HttpStatus.OK,
            fields.isEmpty() ? "No configuration found, frontend should use defaults" : "Configuration retrieved successfully",
            fields
        );
        
        return ResponseEntity.ok(response);
    }

    @Operation(
        summary = "Enregistrer les colonnes visibles",
        description = "Le choix ne vaut que pour le compte connecté."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Choix enregistré"),
        @ApiResponse(responseCode = "400", description = "Liste vide ou colonne inconnue",
            content = @Content(schema = @Schema(implementation = RestResponse.class))),
        @ApiResponse(responseCode = "401", description = "Aucune session active",
            content = @Content(schema = @Schema(implementation = RestResponse.class))),
        @ApiResponse(responseCode = "403", description = "Jeton CSRF absent ou expiré",
            content = @Content(schema = @Schema(implementation = RestResponse.class))),
        @ApiResponse(responseCode = "404", description = "Entité ou type de vue inconnu",
            content = @Content(schema = @Schema(implementation = RestResponse.class)))
    })
    @PutMapping("/{entity}/{componentType}")
    public ResponseEntity<RestResponse<Void>> updateVisibleFields(
            @Parameter(hidden = true) @AuthenticationPrincipal CompteConnecte compte,

            @Parameter(description = "Nom de l'entité", example = "donneesFacebookBrute")
            @PathVariable String entity,
            
            @Parameter(description = "Type de vue : list ou detail", example = "list")
            @PathVariable String componentType,
            
            @Parameter(description = "Champs à afficher", required = true)
            @RequestBody List<String> fields) {
        
        if (fields == null || fields.isEmpty()) {
            // Retourner une erreur formatée proprement
            RestResponse<Void> errorResponse = RestResponse.buildErrorResponse(
                HttpStatus.BAD_REQUEST, 
                "La liste des champs ne peut pas être vide", 
                null
            );
            return ResponseEntity.badRequest().body(errorResponse);
        }

        // Sauvegarde effective
        columnVisibilityService.updateVisibleFields(compte.id(), entity, componentType, fields);
        
        // On renvoie un RestResponse de succès avec un corps valide
        RestResponse<Void> successResponse = RestResponse.buildSuccessResponse(
            HttpStatus.OK,
            "Configuration des colonnes mise à jour avec succès",
            null
        );
        
        return ResponseEntity.ok(successResponse);
    }

    @Operation(
        summary = "Rétablir les colonnes par défaut",
        description = "Oublie le choix du compte connecté et renvoie les valeurs par défaut."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Valeurs par défaut rétablies"),
        @ApiResponse(responseCode = "401", description = "Aucune session active",
            content = @Content(schema = @Schema(implementation = RestResponse.class))),
        @ApiResponse(responseCode = "403", description = "Jeton CSRF absent ou expiré",
            content = @Content(schema = @Schema(implementation = RestResponse.class))),
        @ApiResponse(responseCode = "404", description = "Entité ou type de vue inconnu",
            content = @Content(schema = @Schema(implementation = RestResponse.class)))
    })
    @DeleteMapping("/{entity}/{componentType}")
    public ResponseEntity<RestResponse<List<String>>> resetVisibleFields(
            @Parameter(hidden = true) @AuthenticationPrincipal CompteConnecte compte,

            @Parameter(description = "Nom de l'entité", example = "donneesFacebookBrute")
            @PathVariable String entity,

            @Parameter(description = "Type de vue : list ou detail", example = "list")
            @PathVariable String componentType) {

        return ResponseEntity.ok(RestResponse.buildSuccessResponse(
            HttpStatus.OK,
            "Colonnes par défaut rétablies",
            columnVisibilityService.resetVisibleFields(compte.id(), entity, componentType)
        ));
    }
}
