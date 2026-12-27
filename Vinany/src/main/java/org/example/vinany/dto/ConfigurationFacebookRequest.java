package org.example.vinany.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/**
 * Identifiant et token de la Page, saisis dans la page Collecte.
 */
public class ConfigurationFacebookRequest {

    @NotBlank(message = "L'identifiant de la Page est obligatoire")
    @Pattern(regexp = "\\d{5,30}", message = "L'identifiant de la Page ne contient que des chiffres")
    private String pageId;

    @NotBlank(message = "Le token de la Page est obligatoire")
    private String accessToken;

    public String getPageId() { return pageId; }
    public void setPageId(String pageId) { this.pageId = pageId == null ? null : pageId.trim(); }

    public String getAccessToken() { return accessToken; }
    public void setAccessToken(String accessToken) { this.accessToken = accessToken == null ? null : accessToken.trim(); }
}
