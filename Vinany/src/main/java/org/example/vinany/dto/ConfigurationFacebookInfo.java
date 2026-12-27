package org.example.vinany.dto;

import java.time.LocalDateTime;

/**
 * Page active, au format de l'ancienne configuration unique.
 *
 * source : "INTERFACE" si un jeton est enregistré, sinon "AUCUNE". tokenApercu reste vide.
 */
public record ConfigurationFacebookInfo(
        boolean configuree,
        String source,
        String pageId,
        String nomPage,
        String tokenApercu,
        LocalDateTime dateModification
) {}
