package org.example.vinany.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.example.vinany.dto.AjoutPageRequest;
import org.example.vinany.dto.AliasPageRequest;
import org.example.vinany.dto.CompteConnecte;
import org.example.vinany.dto.JetonPageRequest;
import org.example.vinany.dto.PageInfo;
import org.example.vinany.dto.RestResponse;
import org.example.vinany.services.interfaces.PageService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/** La page visée est celle du chemin. Un en-tête X-Vinany-Rattachement différent est refusé. */
@RestController
@RequestMapping("/pages")
@Tag(name = "Mes pages", description = "Pages Facebook du compte connecté et jetons chiffrés")
public class PagesController {

    private final PageService pages;

    public PagesController(PageService pages) {
        this.pages = pages;
    }

    @Operation(summary = "Lister ses pages",
            description = "La dernière page utilisée vient en premier.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Pages du compte"),
            @ApiResponse(responseCode = "401", description = "Aucune session active",
                    content = @Content(schema = @Schema(implementation = RestResponse.class)))
    })
    @GetMapping
    public List<PageInfo> lister(@Parameter(hidden = true) @AuthenticationPrincipal CompteConnecte compte) {
        return pages.lister(compte.id());
    }

    @Operation(summary = "Enregistrer une page avec son jeton",
            description = "Meta confirme d'abord que le jeton est celui de la page. Une page déjà connue sans jeton garde son historique.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Page enregistrée"),
            @ApiResponse(responseCode = "400", description = "Champ manquant ou non conforme",
                    content = @Content(schema = @Schema(implementation = RestResponse.class))),
            @ApiResponse(responseCode = "401", description = "Aucune session active",
                    content = @Content(schema = @Schema(implementation = RestResponse.class))),
            @ApiResponse(responseCode = "403", description = "Jeton CSRF absent ou expiré, ou mot de passe provisoire à remplacer",
                    content = @Content(schema = @Schema(implementation = RestResponse.class))),
            @ApiResponse(responseCode = "409", description = "Page déjà enregistrée",
                    content = @Content(schema = @Schema(implementation = RestResponse.class))),
            @ApiResponse(responseCode = "422", description = "Jeton expiré, refusé, sans droit ou d'une autre page",
                    content = @Content(schema = @Schema(implementation = RestResponse.class))),
            @ApiResponse(responseCode = "503", description = "Meta ne répond pas ou aucune clé de chiffrement n'est configurée",
                    content = @Content(schema = @Schema(implementation = RestResponse.class)))
    })
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PageInfo ajouter(@Parameter(hidden = true) @AuthenticationPrincipal CompteConnecte compte,
                            @Valid @RequestBody AjoutPageRequest demande) {
        return pages.ajouter(compte.id(), demande.pageId(), demande.accessToken());
    }

    @Operation(summary = "Lire une page")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Fiche de la page"),
            @ApiResponse(responseCode = "401", description = "Aucune session active",
                    content = @Content(schema = @Schema(implementation = RestResponse.class))),
            @ApiResponse(responseCode = "404", description = "Page inconnue ou d'un autre compte",
                    content = @Content(schema = @Schema(implementation = RestResponse.class)))
    })
    @GetMapping("/{id}")
    public PageInfo lire(@Parameter(hidden = true) @AuthenticationPrincipal CompteConnecte compte,
                         @Parameter(description = "Identifiant interne de la page") @PathVariable UUID id) {
        return pages.lire(compte.id(), id);
    }

    @Operation(summary = "Changer le nom local d'une page")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Page renommée"),
            @ApiResponse(responseCode = "400", description = "Champ manquant ou non conforme",
                    content = @Content(schema = @Schema(implementation = RestResponse.class))),
            @ApiResponse(responseCode = "401", description = "Aucune session active",
                    content = @Content(schema = @Schema(implementation = RestResponse.class))),
            @ApiResponse(responseCode = "403", description = "Jeton CSRF absent ou expiré, ou mot de passe provisoire à remplacer",
                    content = @Content(schema = @Schema(implementation = RestResponse.class))),
            @ApiResponse(responseCode = "404", description = "Page inconnue ou d'un autre compte",
                    content = @Content(schema = @Schema(implementation = RestResponse.class)))
    })
    @PatchMapping("/{id}")
    public PageInfo renommer(@Parameter(hidden = true) @AuthenticationPrincipal CompteConnecte compte,
                             @Parameter(description = "Identifiant interne de la page") @PathVariable UUID id,
                             @Valid @RequestBody AliasPageRequest demande) {
        return pages.renommer(compte.id(), id, demande.alias());
    }

    @Operation(summary = "Supprimer une page sans historique",
            description = "Le jeton est effacé avec la page.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Page supprimée"),
            @ApiResponse(responseCode = "401", description = "Aucune session active",
                    content = @Content(schema = @Schema(implementation = RestResponse.class))),
            @ApiResponse(responseCode = "403", description = "Jeton CSRF absent ou expiré, ou mot de passe provisoire à remplacer",
                    content = @Content(schema = @Schema(implementation = RestResponse.class))),
            @ApiResponse(responseCode = "404", description = "Page inconnue ou d'un autre compte",
                    content = @Content(schema = @Schema(implementation = RestResponse.class))),
            @ApiResponse(responseCode = "409", description = "Page avec un historique",
                    content = @Content(schema = @Schema(implementation = RestResponse.class)))
    })
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@Parameter(hidden = true) @AuthenticationPrincipal CompteConnecte compte,
                          @Parameter(description = "Identifiant interne de la page") @PathVariable UUID id) {
        pages.supprimer(compte.id(), id);
    }

    @Operation(summary = "Noter la page comme dernière utilisée",
            description = "Elle sera proposée en premier à la prochaine connexion.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Choix enregistré"),
            @ApiResponse(responseCode = "401", description = "Aucune session active",
                    content = @Content(schema = @Schema(implementation = RestResponse.class))),
            @ApiResponse(responseCode = "403", description = "Jeton CSRF absent ou expiré, ou mot de passe provisoire à remplacer",
                    content = @Content(schema = @Schema(implementation = RestResponse.class))),
            @ApiResponse(responseCode = "404", description = "Page inconnue ou d'un autre compte",
                    content = @Content(schema = @Schema(implementation = RestResponse.class)))
    })
    @PutMapping("/{id}/active")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void activer(@Parameter(hidden = true) @AuthenticationPrincipal CompteConnecte compte,
                        @Parameter(description = "Identifiant interne de la page") @PathVariable UUID id) {
        pages.activer(compte.id(), id);
    }

    @Operation(summary = "Enregistrer ou renouveler le jeton d'une page",
            description = "L'ancien jeton est remplacé seulement si Meta accepte le nouveau pour cette même page.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Jeton enregistré"),
            @ApiResponse(responseCode = "400", description = "Champ manquant ou non conforme",
                    content = @Content(schema = @Schema(implementation = RestResponse.class))),
            @ApiResponse(responseCode = "401", description = "Aucune session active",
                    content = @Content(schema = @Schema(implementation = RestResponse.class))),
            @ApiResponse(responseCode = "403", description = "Jeton CSRF absent ou expiré, ou mot de passe provisoire à remplacer",
                    content = @Content(schema = @Schema(implementation = RestResponse.class))),
            @ApiResponse(responseCode = "404", description = "Page inconnue ou d'un autre compte",
                    content = @Content(schema = @Schema(implementation = RestResponse.class))),
            @ApiResponse(responseCode = "422", description = "Jeton expiré, refusé, sans droit ou d'une autre page",
                    content = @Content(schema = @Schema(implementation = RestResponse.class))),
            @ApiResponse(responseCode = "503", description = "Meta ne répond pas ou aucune clé de chiffrement n'est configurée",
                    content = @Content(schema = @Schema(implementation = RestResponse.class)))
    })
    @PutMapping("/{id}/acces")
    public PageInfo enregistrerJeton(@Parameter(hidden = true) @AuthenticationPrincipal CompteConnecte compte,
                                     @Parameter(description = "Identifiant interne de la page") @PathVariable UUID id,
                                     @Valid @RequestBody JetonPageRequest demande) {
        return pages.enregistrerJeton(compte.id(), id, demande.accessToken());
    }

    @Operation(summary = "Oublier le jeton d'une page",
            description = "Les publications et les modèles sont conservés.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Jeton effacé"),
            @ApiResponse(responseCode = "401", description = "Aucune session active",
                    content = @Content(schema = @Schema(implementation = RestResponse.class))),
            @ApiResponse(responseCode = "403", description = "Jeton CSRF absent ou expiré, ou mot de passe provisoire à remplacer",
                    content = @Content(schema = @Schema(implementation = RestResponse.class))),
            @ApiResponse(responseCode = "404", description = "Page inconnue ou d'un autre compte",
                    content = @Content(schema = @Schema(implementation = RestResponse.class)))
    })
    @DeleteMapping("/{id}/acces")
    public PageInfo oublierJeton(@Parameter(hidden = true) @AuthenticationPrincipal CompteConnecte compte,
                                 @Parameter(description = "Identifiant interne de la page") @PathVariable UUID id) {
        return pages.oublierJeton(compte.id(), id);
    }

    @Operation(summary = "Contrôler le jeton enregistré auprès de Meta",
            description = "Un refus de Meta change l'état de la page. Une panne ne le change pas.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Contrôle terminé, voir acces.etatCode"),
            @ApiResponse(responseCode = "401", description = "Aucune session active",
                    content = @Content(schema = @Schema(implementation = RestResponse.class))),
            @ApiResponse(responseCode = "403", description = "Jeton CSRF absent ou expiré, ou mot de passe provisoire à remplacer",
                    content = @Content(schema = @Schema(implementation = RestResponse.class))),
            @ApiResponse(responseCode = "404", description = "Page inconnue ou d'un autre compte",
                    content = @Content(schema = @Schema(implementation = RestResponse.class))),
            @ApiResponse(responseCode = "409", description = "Jeton enregistré illisible avec les clés du poste",
                    content = @Content(schema = @Schema(implementation = RestResponse.class))),
            @ApiResponse(responseCode = "422", description = "Aucun jeton enregistré",
                    content = @Content(schema = @Schema(implementation = RestResponse.class))),
            @ApiResponse(responseCode = "503", description = "Meta ne répond pas ou aucune clé de chiffrement n'est configurée",
                    content = @Content(schema = @Schema(implementation = RestResponse.class)))
    })
    @PostMapping("/{id}/verifier")
    public PageInfo verifier(@Parameter(hidden = true) @AuthenticationPrincipal CompteConnecte compte,
                             @Parameter(description = "Identifiant interne de la page") @PathVariable UUID id) {
        return pages.verifier(compte.id(), id);
    }
}
