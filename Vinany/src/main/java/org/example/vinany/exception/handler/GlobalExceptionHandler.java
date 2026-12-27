package org.example.vinany.exception.handler;

import lombok.extern.slf4j.Slf4j;
import org.example.vinany.dto.RestResponse;
import org.example.vinany.exception.CompteException;
import org.example.vinany.exception.InternalServerErrorException;
import org.example.vinany.exception.ResourceNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.LinkedHashMap;
import java.util.Map;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<RestResponse<Void>> handleEntityNotFoundException(ResourceNotFoundException ex) {
        RestResponse<Void> response = RestResponse.buildErrorResponse(HttpStatus.NOT_FOUND, ex.getMessage(), null);
        log.info("Resource not found : {}", ex.getMessage(), ex);        
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
    }

    @ExceptionHandler(CompteException.class)
    public ResponseEntity<RestResponse<Map<String, String>>> handleCompteException(CompteException ex) {
        return ResponseEntity.status(ex.getStatut()).body(
                RestResponse.buildErrorResponse(ex.getStatut(), ex.getMessage(), Map.of("code", ex.getCode())));
    }

    /** N'écrit pas l'exception dans les journaux : elle contient la valeur refusée, parfois un secret. */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<RestResponse<Map<String, String>>> handleValidation(MethodArgumentNotValidException ex) {
        Map<String, String> erreurs = new LinkedHashMap<>();
        for (FieldError e : ex.getBindingResult().getFieldErrors()) {
            erreurs.putIfAbsent(e.getField(), e.getDefaultMessage());
        }
        log.info("Invalid request fields : {}", erreurs.keySet());
        String message = erreurs.values().stream().findFirst().orElse("Demande invalide.");
        return ResponseEntity.badRequest().body(
                RestResponse.buildErrorResponse(HttpStatus.BAD_REQUEST, message, erreurs));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<RestResponse<Void>> handleIllisible(HttpMessageNotReadableException ex) {
        log.info("Unreadable request body");
        return ResponseEntity.badRequest().body(
                RestResponse.buildErrorResponse(HttpStatus.BAD_REQUEST, "Le contenu de la demande est illisible.", null));
    }

    @ExceptionHandler(InternalServerErrorException.class)
    public ResponseEntity<RestResponse<Void>> handleInternalServerErrorException(InternalServerErrorException ex) {
        RestResponse<Void> response = RestResponse.buildErrorResponse(HttpStatus.INTERNAL_SERVER_ERROR, ex.getMessage(), null);
        log.error("An internal error occurred : {}", ex.getMessage(), ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<RestResponse<Void>> handleIllegalArgumentException(IllegalArgumentException ex) {
        RestResponse<Void> response = RestResponse.buildErrorResponse(HttpStatus.BAD_REQUEST, ex.getMessage(), null);
        log.error("Illegal argument provided : {}", ex.getMessage(), ex);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<RestResponse<Void>> handleDataIntegrityViolationException(
    DataIntegrityViolationException ex
    ) {
    RestResponse<Void> response = RestResponse.buildErrorResponse(
        HttpStatus.CONFLICT, "Constraint violation" , null);
        log.error("Database constraint violation: {}", ex.getMessage(), ex);
        return ResponseEntity.status(HttpStatus.CONFLICT).body(response);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<RestResponse<Void>> handleGenericException(Exception ex) {
        RestResponse<Void> response = RestResponse.buildErrorResponse(HttpStatus.INTERNAL_SERVER_ERROR, "An unexpected error occurred", null);
        log.error("An unexpected error occurred : {}", ex.getMessage(), ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
    }

}
