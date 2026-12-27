package org.example.vinany.exception;

/** Meta n'accepte plus le jeton pendant une collecte. Le message ne contient pas le jeton. */
public class JetonRefuseException extends RuntimeException {

    public JetonRefuseException(String message) {
        super(message);
    }
}
