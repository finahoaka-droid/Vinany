package org.example.vinany.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

/** Refus lié au compte ou à la session. Le code est stable, le message s'affiche à l'utilisateur. */
@Getter
public class CompteException extends RuntimeException {

    private final HttpStatus statut;
    private final String code;

    public CompteException(HttpStatus statut, String code, String message) {
        super(message);
        this.statut = statut;
        this.code = code;
    }
}
