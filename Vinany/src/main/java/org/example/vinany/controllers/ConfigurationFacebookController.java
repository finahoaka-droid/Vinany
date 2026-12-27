package org.example.vinany.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.example.vinany.dto.ConfigurationFacebookInfo;
import org.example.vinany.dto.ConfigurationFacebookRequest;
import org.example.vinany.services.FacebookConfigService;
import org.example.vinany.services.FacebookGraphApiService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * Configuration de la page Facebook depuis l'interface.
 *
 * GET /configuration/facebook → page configurée et aperçu masqué du token
 * PUT /configuration/facebook → vérifie le token auprès de Meta, puis l'enregistre
 */
@RestController
@RequestMapping("/configuration/facebook")
@Tag(name = "Configuration Facebook", description = "Identifiant de la Page et token de Page saisis depuis l'interface")
public class ConfigurationFacebookController {

    private final FacebookConfigService   configService;
    private final FacebookGraphApiService graphApi;

    public ConfigurationFacebookController(FacebookConfigService configService,
                                           FacebookGraphApiService graphApi) {
        this.configService = configService;
        this.graphApi      = graphApi;
    }

    @Operation(summary = "Lire la configuration (le token n'est jamais renvoyé en entier)")
    @GetMapping
    public ResponseEntity<ConfigurationFacebookInfo> lire() {
        return ResponseEntity.ok(configService.getInfo());
    }

    @Operation(summary = "Vérifier puis enregistrer l'identifiant et le token de la Page")
    @PutMapping
    public ResponseEntity<?> enregistrer(@Valid @RequestBody ConfigurationFacebookRequest request) {
        FacebookGraphApiService.VerificationToken verif =
                graphApi.verifierTokenDePage(request.getPageId(), request.getAccessToken());
        if (!verif.valide()) {
            return ResponseEntity.badRequest().body(Map.of("message", verif.message()));
        }
        return ResponseEntity.ok(
                configService.enregistrer(request.getPageId(), request.getAccessToken(), verif.nomPage()));
    }
}
