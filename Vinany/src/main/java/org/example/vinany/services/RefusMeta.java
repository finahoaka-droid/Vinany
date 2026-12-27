package org.example.vinany.services;

import lombok.Getter;

/** Appel refusé par Meta. Porte seulement le code : le message de Meta peut citer un secret. */
@Getter
public class RefusMeta extends RuntimeException {

    /** Panne, quota ou réseau : le refus ne dit rien du jeton. */
    private final boolean temporaire;

    public RefusMeta(String code, boolean temporaire) {
        super(code == null ? "Meta ne répond pas" : code);
        this.temporaire = temporaire;
    }
}
