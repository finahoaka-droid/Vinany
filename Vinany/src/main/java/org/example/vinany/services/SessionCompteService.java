package org.example.vinany.services;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.example.vinany.dto.CompteConnecte;
import org.example.vinany.models.Utilisateur;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.stereotype.Service;

/** Ouvre et ferme la session HTTP d'un compte. */
@Service
public class SessionCompteService {

    private final SecurityContextRepository contextes;

    public SessionCompteService(SecurityContextRepository contextes) {
        this.contextes = contextes;
    }

    /**
     * Repart d'une session vierge : l'identifiant, le jeton CSRF et tout état antérieur changent.
     * Les droits ne sont pas enregistrés, SessionCompteFilter les relit en base.
     */
    public void ouvrir(Utilisateur u, HttpServletRequest request, HttpServletResponse response) {
        fermer(request);
        request.getSession(true);
        SecurityContext contexte = SecurityContextHolder.createEmptyContext();
        contexte.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                new CompteConnecte(u.getId(), u.getIdentifiant(), u.getVersionSecurite()), null,
                AuthorityUtils.NO_AUTHORITIES));
        SecurityContextHolder.setContext(contexte);
        contextes.saveContext(contexte, request, response);
    }

    public void fermer(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) session.invalidate();
        SecurityContextHolder.clearContext();
    }
}
