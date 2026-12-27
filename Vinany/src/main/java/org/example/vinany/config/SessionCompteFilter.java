package org.example.vinany.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.example.vinany.dto.CompteConnecte;
import org.example.vinany.models.Utilisateur;
import org.example.vinany.repositories.UtilisateurRepository;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/**
 * Relit le compte à chaque requête. Un compte supprimé, désactivé ou dont le mot de passe a changé
 * perd aussitôt ses sessions, même si le changement vient d'un autre processus.
 */
public class SessionCompteFilter extends OncePerRequestFilter {

    private final UtilisateurRepository utilisateurs;

    public SessionCompteFilter(UtilisateurRepository utilisateurs) {
        this.utilisateurs = utilisateurs;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Authentication a = SecurityContextHolder.getContext().getAuthentication();
        if (a != null && a.getPrincipal() instanceof CompteConnecte compte) {
            Utilisateur u = utilisateurs.findById(compte.id()).orElse(null);
            SecurityContext contexte = SecurityContextHolder.createEmptyContext();
            if (u == null || !u.estActif() || u.getVersionSecurite() != compte.versionSecurite()) {
                HttpSession session = request.getSession(false);
                if (session != null) session.invalidate();
            } else {
                contexte.setAuthentication(
                        UsernamePasswordAuthenticationToken.authenticated(compte, null, droits(u)));
            }
            SecurityContextHolder.setContext(contexte);
        }
        chain.doFilter(request, response);
    }

    private List<GrantedAuthority> droits(Utilisateur u) {
        if (u.isMotDePasseAChanger()) {
            return AuthorityUtils.createAuthorityList(Droits.MOT_DE_PASSE_A_CHANGER);
        }
        return utilisateurs.possedeUnePage(u.getId())
                ? AuthorityUtils.createAuthorityList(Droits.COMPTE_PRET, Droits.ACCES_DONNEES)
                : AuthorityUtils.createAuthorityList(Droits.COMPTE_PRET);
    }
}
