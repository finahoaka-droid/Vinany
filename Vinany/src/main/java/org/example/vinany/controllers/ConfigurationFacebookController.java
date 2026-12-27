package org.example.vinany.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.example.vinany.dto.ConfigurationFacebookInfo;
import org.example.vinany.dto.PageActive;
import org.example.vinany.dto.PageInfo;
import org.example.vinany.dto.RestResponse;
import org.example.vinany.exception.CompteException;
import org.example.vinany.models.TypeRattachement;
import org.example.vinany.services.interfaces.PageService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

/** Ancienne configuration unique du poste. Les jetons se gèrent maintenant par page, avec PagesController. */
@RestController
@RequestMapping("/configuration/facebook")
@Tag(name = "Configuration Facebook", description = "Lecture de la page active, conservée pour compatibilité")
public class ConfigurationFacebookController {

    private final PageService pages;

    public ConfigurationFacebookController(PageService pages) {
        this.pages = pages;
    }

    @Operation(summary = "Lire la page active", description = "Le jeton n'est jamais renvoyé, même partiellement.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Page active"),
            @ApiResponse(responseCode = "404", description = "Page inconnue ou d'un autre compte",
                    content = @Content(schema = @Schema(implementation = RestResponse.class))),
            @ApiResponse(responseCode = "422", description = "Plusieurs pages et aucun choix transmis",
                    content = @Content(schema = @Schema(implementation = RestResponse.class)))
    })
    @GetMapping
    public ConfigurationFacebookInfo lire(
            @Parameter(hidden = true) @RequestAttribute(PageActive.ATTRIBUT) PageActive active) {
        PageInfo page = pages.lire(active.compteId(), active.id());
        boolean enregistree = TypeRattachement.ENREGISTREE.equals(page.typeCode());
        return new ConfigurationFacebookInfo(enregistree, enregistree ? "INTERFACE" : "AUCUNE",
                page.fbPageId(), page.nomOfficiel(), null, null);
    }

    @Operation(summary = "Route retirée", description = "Utiliser POST /pages ou PUT /pages/{id}/acces.", deprecated = true)
    @ApiResponse(responseCode = "410", description = "Route retirée",
            content = @Content(schema = @Schema(implementation = RestResponse.class)))
    @PutMapping
    public void enregistrer() {
        throw new CompteException(HttpStatus.GONE, "ROUTE_RETIREE",
                "Les jetons s'enregistrent maintenant depuis « Mes pages ».");
    }
}
