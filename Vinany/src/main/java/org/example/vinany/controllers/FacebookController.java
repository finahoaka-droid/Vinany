package org.example.vinany.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.example.vinany.dto.AutorisationFacebookRequest;
import org.example.vinany.dto.ChoixFacebook;
import org.example.vinany.dto.CompteConnecte;
import org.example.vinany.dto.ConfirmationFacebookRequest;
import org.example.vinany.dto.RestResponse;
import org.example.vinany.dto.ResultatPageFacebook;
import org.example.vinany.services.interfaces.AutorisationFacebookService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/facebook")
@Tag(name = "Facebook", description = "Ajout ou reconnexion d'une page par le consentement Facebook")
public class FacebookController {

    private final AutorisationFacebookService autorisations;

    public FacebookController(AutorisationFacebookService autorisations) {
        this.autorisations = autorisations;
    }

    @Operation(summary = "Savoir si l'ajout via Facebook est configuré",
            description = "Sans application Meta configurée, seule la saisie d'un jeton est possible.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Champ disponible"),
            @ApiResponse(responseCode = "401", description = "Aucune session active",
                    content = @Content(schema = @Schema(implementation = RestResponse.class)))
    })
    @GetMapping("/disponibilite")
    public Map<String, Boolean> disponibilite() {
        return Map.of("disponible", autorisations.estDisponible());
    }

    @Operation(summary = "Préparer le consentement Facebook",
            description = "Renvoie l'adresse à ouvrir. Elle est valable dix minutes, une seule fois et dans cette session.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Champ url"),
            @ApiResponse(responseCode = "401", description = "Aucune session active",
                    content = @Content(schema = @Schema(implementation = RestResponse.class))),
            @ApiResponse(responseCode = "403", description = "Jeton CSRF absent ou expiré, ou mot de passe provisoire à remplacer",
                    content = @Content(schema = @Schema(implementation = RestResponse.class))),
            @ApiResponse(responseCode = "404", description = "Page à reconnecter inconnue ou d'un autre compte",
                    content = @Content(schema = @Schema(implementation = RestResponse.class))),
            @ApiResponse(responseCode = "503", description = "Application Meta ou clé de chiffrement non configurée",
                    content = @Content(schema = @Schema(implementation = RestResponse.class)))
    })
    @PostMapping("/autorisation")
    public Map<String, String> demander(@Parameter(hidden = true) @AuthenticationPrincipal CompteConnecte compte,
                                        @Parameter(hidden = true) HttpSession session,
                                        @RequestBody AutorisationFacebookRequest demande) {
        return Map.of("url", autorisations.demander(compte.id(), session, demande.aReconnecter()));
    }

    @Operation(summary = "Recevoir le retour de Meta",
            description = "Appelée par le navigateur après le consentement. Redirige vers l'interface, sans code ni jeton.")
    @ApiResponses(@ApiResponse(responseCode = "302", description = "Redirection vers le choix des pages ou vers une explication"))
    @GetMapping("/retour")
    public ResponseEntity<Void> retour(
            @Parameter(hidden = true) HttpServletRequest requete,
            @Parameter(description = "Valeur transmise au départ") @RequestParam(name = "state", required = false) String etat,
            @Parameter(description = "Code à usage unique de Meta") @RequestParam(required = false) String code,
            @Parameter(description = "Motif d'un refus") @RequestParam(name = "error", required = false) String erreur) {
        return ResponseEntity.status(HttpStatus.FOUND)
                .location(URI.create(autorisations.retour(requete.getSession(false), etat, code, erreur)))
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .header("Referrer-Policy", "no-referrer")
                .build();
    }

    @Operation(summary = "Lire les pages accordées", description = "Noms et identifiants, sans jeton.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Pages à confirmer"),
            @ApiResponse(responseCode = "401", description = "Aucune session active",
                    content = @Content(schema = @Schema(implementation = RestResponse.class))),
            @ApiResponse(responseCode = "404", description = "Autorisation expirée, déjà utilisée ou d'une autre session",
                    content = @Content(schema = @Schema(implementation = RestResponse.class)))
    })
    @GetMapping("/choix/{ref}")
    public ChoixFacebook choix(@Parameter(hidden = true) @AuthenticationPrincipal CompteConnecte compte,
                               @Parameter(hidden = true) HttpSession session,
                               @Parameter(description = "Référence reçue au retour de Meta") @PathVariable String ref) {
        return autorisations.choix(compte.id(), session, ref);
    }

    @Operation(summary = "Enregistrer les pages choisies",
            description = "Chaque page est vérifiée puis enregistrée séparément. Lire le résultat de chacune.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Résultat par page"),
            @ApiResponse(responseCode = "400", description = "Aucune page choisie",
                    content = @Content(schema = @Schema(implementation = RestResponse.class))),
            @ApiResponse(responseCode = "401", description = "Aucune session active",
                    content = @Content(schema = @Schema(implementation = RestResponse.class))),
            @ApiResponse(responseCode = "403", description = "Jeton CSRF absent ou expiré, ou mot de passe provisoire à remplacer",
                    content = @Content(schema = @Schema(implementation = RestResponse.class))),
            @ApiResponse(responseCode = "404", description = "Autorisation expirée, déjà utilisée ou d'une autre session",
                    content = @Content(schema = @Schema(implementation = RestResponse.class))),
            @ApiResponse(responseCode = "422", description = "Page absente de cette autorisation",
                    content = @Content(schema = @Schema(implementation = RestResponse.class)))
    })
    @PostMapping("/choix/{ref}/confirmer")
    public List<ResultatPageFacebook> confirmer(
            @Parameter(hidden = true) @AuthenticationPrincipal CompteConnecte compte,
            @Parameter(hidden = true) HttpSession session,
            @Parameter(description = "Référence reçue au retour de Meta") @PathVariable String ref,
            @Valid @RequestBody ConfirmationFacebookRequest demande) {
        return autorisations.confirmer(compte.id(), session, ref, demande.pages());
    }

    @Operation(summary = "Abandonner une autorisation", description = "Les jetons reçus de Meta sont effacés de la mémoire.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Autorisation abandonnée"),
            @ApiResponse(responseCode = "401", description = "Aucune session active",
                    content = @Content(schema = @Schema(implementation = RestResponse.class))),
            @ApiResponse(responseCode = "403", description = "Jeton CSRF absent ou expiré, ou mot de passe provisoire à remplacer",
                    content = @Content(schema = @Schema(implementation = RestResponse.class)))
    })
    @DeleteMapping("/choix/{ref}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void abandonner(@Parameter(hidden = true) HttpSession session,
                           @Parameter(description = "Référence reçue au retour de Meta") @PathVariable String ref) {
        autorisations.abandonner(session, ref);
    }
}
