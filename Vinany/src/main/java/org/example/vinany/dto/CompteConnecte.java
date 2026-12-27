package org.example.vinany.dto;

import java.io.Serializable;
import java.util.UUID;

/** Compte porté par la session. La version de sécurité est comparée à la base à chaque requête. */
public record CompteConnecte(UUID id, String identifiant, int versionSecurite) implements Serializable {
}
