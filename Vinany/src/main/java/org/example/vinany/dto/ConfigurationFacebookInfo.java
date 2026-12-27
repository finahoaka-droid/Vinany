package org.example.vinany.dto;

import java.time.LocalDateTime;

/**
 * Ce que l'interface peut afficher de la configuration : jamais le token entier.
 *
 * source : "INTERFACE" (saisi dans Vinany), "ENVIRONNEMENT" (variables FACEBOOK_*) ou "AUCUNE".
 */
public record ConfigurationFacebookInfo(
        boolean configuree,
        String source,
        String pageId,
        String nomPage,
        String tokenApercu,
        LocalDateTime dateModification
) {}
