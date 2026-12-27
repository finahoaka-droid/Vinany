package org.example.vinany.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.example.vinany.dto.*;
import org.example.vinany.models.Utilisateur;
import org.example.vinany.services.SessionCompteService;
import org.example.vinany.services.interfaces.CompteService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/auth")
@Tag(name = "Comptes et sessions", description = "Inscription, connexion, mot de passe et suppression du compte")
public class AuthController {

    private final CompteService comptes;
    private final SessionCompteService sessions;

    public AuthController(CompteService comptes, SessionCompteService sessions) {
        this.comptes = comptes;
        this.sessions = sessions;
    }

    @Operation(summary = "Obtenir le jeton CSRF de la session",
            description = "À relire après une connexion, une déconnexion ou un changement de mot de passe.")
    @ApiResponse(responseCode = "200", description = "Jeton à renvoyer dans l'en-tête indiqué")
    @SecurityRequirements
    @GetMapping("/csrf")
    public JetonCsrf csrf(@Parameter(hidden = true) CsrfToken jeton) {
        return new JetonCsrf(jeton.getHeaderName(), jeton.getToken());
    }

    @Operation(summary = "Créer un compte et ouvrir sa session")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Compte créé, session ouverte"),
            @ApiResponse(responseCode = "400", description = "Identifiant ou mot de passe non conforme",
                    content = @Content(schema = @Schema(implementation = RestResponse.class))),
            @ApiResponse(responseCode = "403", description = "Jeton CSRF absent ou expiré",
                    content = @Content(schema = @Schema(implementation = RestResponse.class))),
            @ApiResponse(responseCode = "409", description = "Identifiant déjà utilisé",
                    content = @Content(schema = @Schema(implementation = RestResponse.class)))
    })
    @SecurityRequirements
    @PostMapping("/inscription")
    public ResponseEntity<CompteInfo> inscrire(@Valid @RequestBody InscriptionRequest demande,
                                               HttpServletRequest request, HttpServletResponse response) {
        Utilisateur u = comptes.inscrire(demande.getIdentifiant(), demande.getMotDePasse());
        sessions.ouvrir(u, request, response);
        return ResponseEntity.status(HttpStatus.CREATED).body(comptes.lire(u.getId()));
    }

    @Operation(summary = "Ouvrir une session")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Session ouverte"),
            @ApiResponse(responseCode = "400", description = "Champ manquant",
                    content = @Content(schema = @Schema(implementation = RestResponse.class))),
            @ApiResponse(responseCode = "401", description = "Identifiant ou mot de passe incorrect",
                    content = @Content(schema = @Schema(implementation = RestResponse.class))),
            @ApiResponse(responseCode = "403", description = "Jeton CSRF absent ou expiré",
                    content = @Content(schema = @Schema(implementation = RestResponse.class))),
            @ApiResponse(responseCode = "429", description = "Trop de tentatives, attente imposée",
                    content = @Content(schema = @Schema(implementation = RestResponse.class)))
    })
    @SecurityRequirements
    @PostMapping("/connexion")
    public CompteInfo connecter(@Valid @RequestBody ConnexionRequest demande,
                                HttpServletRequest request, HttpServletResponse response) {
        Utilisateur u = comptes.authentifier(
                demande.getIdentifiant(), demande.getMotDePasse(), request.getRemoteAddr());
        sessions.ouvrir(u, request, response);
        return comptes.lire(u.getId());
    }

    @Operation(summary = "Lire le compte connecté")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Compte de la session"),
            @ApiResponse(responseCode = "401", description = "Aucune session active",
                    content = @Content(schema = @Schema(implementation = RestResponse.class)))
    })
    @GetMapping("/moi")
    public CompteInfo moi(@Parameter(hidden = true) @AuthenticationPrincipal CompteConnecte compte) {
        return comptes.lire(compte.id());
    }

    @Operation(summary = "Fermer la session")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Session fermée"),
            @ApiResponse(responseCode = "401", description = "Aucune session active",
                    content = @Content(schema = @Schema(implementation = RestResponse.class))),
            @ApiResponse(responseCode = "403", description = "Jeton CSRF absent ou expiré",
                    content = @Content(schema = @Schema(implementation = RestResponse.class)))
    })
    @PostMapping("/deconnexion")
    public ResponseEntity<Void> deconnecter(HttpServletRequest request) {
        sessions.fermer(request);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Changer le mot de passe",
            description = "Ferme les autres sessions du compte. Obligatoire après une réinitialisation.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Mot de passe remplacé"),
            @ApiResponse(responseCode = "400", description = "Nouveau mot de passe non conforme",
                    content = @Content(schema = @Schema(implementation = RestResponse.class))),
            @ApiResponse(responseCode = "401", description = "Aucune session active",
                    content = @Content(schema = @Schema(implementation = RestResponse.class))),
            @ApiResponse(responseCode = "403", description = "Jeton CSRF absent ou expiré",
                    content = @Content(schema = @Schema(implementation = RestResponse.class))),
            @ApiResponse(responseCode = "422", description = "Mot de passe actuel incorrect ou nouveau identique",
                    content = @Content(schema = @Schema(implementation = RestResponse.class))),
            @ApiResponse(responseCode = "429", description = "Trop de tentatives, attente imposée",
                    content = @Content(schema = @Schema(implementation = RestResponse.class)))
    })
    @PostMapping("/mot-de-passe")
    public CompteInfo changerMotDePasse(@Parameter(hidden = true) @AuthenticationPrincipal CompteConnecte compte,
                                        @Valid @RequestBody ChangementMotDePasseRequest demande,
                                        HttpServletRequest request, HttpServletResponse response) {
        Utilisateur u = comptes.changerMotDePasse(
                compte.id(), demande.getAncienMotDePasse(), demande.getNouveauMotDePasse());
        sessions.ouvrir(u, request, response);
        return comptes.lire(u.getId());
    }

    @Operation(summary = "Supprimer définitivement son compte",
            description = "Refusé si une page du compte possède des publications ou des modèles.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Compte, préférences et pages effacés, session fermée"),
            @ApiResponse(responseCode = "401", description = "Aucune session active",
                    content = @Content(schema = @Schema(implementation = RestResponse.class))),
            @ApiResponse(responseCode = "403", description = "Jeton CSRF absent ou expiré",
                    content = @Content(schema = @Schema(implementation = RestResponse.class))),
            @ApiResponse(responseCode = "409", description = "Le compte possède encore des données",
                    content = @Content(schema = @Schema(implementation = RestResponse.class))),
            @ApiResponse(responseCode = "422", description = "Mot de passe incorrect",
                    content = @Content(schema = @Schema(implementation = RestResponse.class))),
            @ApiResponse(responseCode = "429", description = "Trop de tentatives, attente imposée",
                    content = @Content(schema = @Schema(implementation = RestResponse.class)))
    })
    @DeleteMapping("/moi")
    public ResponseEntity<Void> supprimer(@Parameter(hidden = true) @AuthenticationPrincipal CompteConnecte compte,
                                          @Valid @RequestBody SuppressionCompteRequest demande,
                                          HttpServletRequest request) {
        comptes.supprimer(compte.id(), demande.getMotDePasse());
        sessions.fermer(request);
        return ResponseEntity.noContent().build();
    }
}
