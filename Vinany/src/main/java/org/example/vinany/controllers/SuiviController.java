package org.example.vinany.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.example.vinany.dto.SuiviResultat;
import org.example.vinany.services.SuiviService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/suivi")
@Tag(name = "Suivi des publications", description = "Estimations avant publication, à 3 h et à 24 h, puis résultat réel")
public class SuiviController {

    private final SuiviService suiviService;

    public SuiviController(SuiviService suiviService) {
        this.suiviService = suiviService;
    }

    @Operation(summary = "Lire le suivi des 30 derniers jours",
            description = "Ne contacte pas Facebook. Le bilan compte seulement les estimations faites dans les "
                    + "6 jours suivant la publication, avant que le résultat puisse être collecté.")
    @ApiResponse(responseCode = "200", description = "Suivi, éventuellement vide")
    @GetMapping("/publications")
    public ResponseEntity<SuiviResultat> lire() {
        return ResponseEntity.ok(suiviService.lire());
    }

    @Operation(summary = "Relever les publications maintenant",
            description = "Lit Facebook en tâche de fond, sans rien y modifier. Le même relevé a lieu seul toutes les "
                    + "15 minutes. Sans effet si un relevé ou une collecte est déjà en cours.")
    @ApiResponses(@ApiResponse(responseCode = "202", description = "État du suivi, à relire jusqu'à la fin du relevé"))
    @PostMapping("/releve")
    public ResponseEntity<SuiviResultat> relever() {
        suiviService.lancerReleve();
        return ResponseEntity.accepted().body(suiviService.lire());
    }
}
