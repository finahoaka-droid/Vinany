package org.example.vinany.config;

import lombok.Getter;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;

/** Refus lié à la page choisie, traduit par ReponseSecurite. */
@Getter
public class RefusPage extends AccessDeniedException {

    private final HttpStatus statut;
    private final String code;

    public RefusPage(HttpStatus statut, String code, String message) {
        super(message);
        this.statut = statut;
        this.code = code;
    }
}
