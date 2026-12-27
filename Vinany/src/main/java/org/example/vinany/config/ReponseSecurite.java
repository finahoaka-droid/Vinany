package org.example.vinany.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.example.vinany.dto.RestResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.csrf.CsrfException;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/** Refus des filtres de sécurité, au même format que les autres erreurs de l'API. */
@Component
public class ReponseSecurite implements AuthenticationEntryPoint, AccessDeniedHandler {

    private final ObjectMapper json;

    public ReponseSecurite(ObjectMapper json) {
        this.json = json;
    }

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response, AuthenticationException e)
            throws IOException {
        ecrire(response, HttpStatus.UNAUTHORIZED, "SESSION_REQUISE", "Connectez-vous pour continuer.");
    }

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response, AccessDeniedException e)
            throws IOException {
        if (e instanceof CsrfException) {
            ecrire(response, HttpStatus.FORBIDDEN, "CSRF_INVALIDE", "La page a expiré. Rechargez-la puis réessayez.");
        } else if (e instanceof RefusPage refus) {
            ecrire(response, refus.getStatut(), refus.getCode(), refus.getMessage());
        } else if (possede(Droits.MOT_DE_PASSE_A_CHANGER)) {
            ecrire(response, HttpStatus.FORBIDDEN, Droits.MOT_DE_PASSE_A_CHANGER,
                    "Remplacez d'abord votre mot de passe provisoire.");
        } else {
            ecrire(response, HttpStatus.FORBIDDEN, "ACCES_REFUSE", "Cette action n'est pas autorisée.");
        }
    }

    private static boolean possede(String droit) {
        Authentication a = SecurityContextHolder.getContext().getAuthentication();
        return a != null && a.getAuthorities().stream().anyMatch(d -> droit.equals(d.getAuthority()));
    }

    private void ecrire(HttpServletResponse response, HttpStatus statut, String code, String message)
            throws IOException {
        response.setStatus(statut.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        json.writeValue(response.getWriter(),
                RestResponse.buildErrorResponse(statut, message, Map.of("code", code)));
    }
}
