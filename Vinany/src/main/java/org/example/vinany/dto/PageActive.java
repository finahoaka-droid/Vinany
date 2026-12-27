package org.example.vinany.dto;

import java.util.UUID;

/** Page choisie par la requête, après contrôle de son propriétaire. Déposée par AccesPageActive. */
public record PageActive(UUID id, UUID compteId, String fbPageId, String nom) {

    public static final String EN_TETE = "X-Vinany-Rattachement";
    public static final String ATTRIBUT = "vinany.pageActive";
}
