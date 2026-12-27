package org.example.vinany.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;
import java.util.Map;

@Schema(description = "Classes proposées pour une cible, avec le modèle dont elles viennent")
public record ObjectifCible(
        @Schema(description = "Dernier modèle de la page, absent s'il n'y en a pas") VersionModele modele,
        @Schema(description = "Classes du modèle", example = "[\"faible\",\"eleve\"]") List<String> classes,
        @Schema(description = "Tranche de chaque classe", example = "{\"faible\":\"0 à 16 réactions\"}") Map<String, String> descriptions
) {
}
