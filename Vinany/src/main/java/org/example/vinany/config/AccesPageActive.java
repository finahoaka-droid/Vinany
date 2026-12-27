package org.example.vinany.config;

import jakarta.servlet.http.HttpServletRequest;
import org.example.vinany.dto.CompteConnecte;
import org.example.vinany.dto.PageActive;
import org.example.vinany.models.RattachementPage;
import org.example.vinany.repositories.RattachementPageRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/**
 * Détermine la page de la requête avec l'en-tête X-Vinany-Rattachement et vérifie son propriétaire.
 * La page d'un autre compte reçoit la même réponse qu'une page inexistante.
 */
@Component
public class AccesPageActive {

    private final RattachementPageRepository pages;

    public AccesPageActive(RattachementPageRepository pages) {
        this.pages = pages;
    }

    /** La page appartient au compte. */
    public AuthorizationManager<RequestAuthorizationContext> pageDuCompte() {
        return (compte, contexte) -> autoriser(compte.get(), contexte.getRequest(), false);
    }

    /** La page appartient au compte et les données du poste sont les siennes. */
    public AuthorizationManager<RequestAuthorizationContext> pageAvecDonnees() {
        return (compte, contexte) -> autoriser(compte.get(), contexte.getRequest(), true);
    }

    /** Le chemin désigne la page. Un en-tête qui en désigne une autre révèle une erreur du client. */
    public AuthorizationManager<RequestAuthorizationContext> pageDuChemin() {
        return (compte, contexte) -> {
            String enTete = contexte.getRequest().getHeader(PageActive.EN_TETE);
            if (enTete != null && !enTete.isBlank() && !enTete.trim().equalsIgnoreCase(contexte.getVariables().get("id"))) {
                throw new RefusPage(HttpStatus.CONFLICT, "PAGE_INCOHERENTE",
                        "La page active et la page demandée sont différentes.");
            }
            return new AuthorizationDecision(estPret(compte.get()));
        };
    }

    private static boolean estPret(Authentication a) {
        return a != null && a.getAuthorities().stream().anyMatch(d -> Droits.COMPTE_PRET.equals(d.getAuthority()));
    }

    private AuthorizationDecision autoriser(Authentication a, HttpServletRequest requete, boolean donnees) {
        if (!estPret(a) || !(a.getPrincipal() instanceof CompteConnecte compte)) {
            return new AuthorizationDecision(false);
        }
        RattachementPage page = choisir(compte.id(), requete.getHeader(PageActive.EN_TETE));
        if (donnees && !pages.detientLesDonnees(page.getId())) {
            throw new RefusPage(HttpStatus.FORBIDDEN, "DONNEES_PAGE_INDISPONIBLES",
                    "La collecte et l'analyse ne sont pas encore ouvertes pour cette page.");
        }
        requete.setAttribute(PageActive.ATTRIBUT, new PageActive(page.getId(), compte.id(), page.getFbPageId(),
                page.getAlias() != null ? page.getAlias() : page.getNomOfficiel()));
        return new AuthorizationDecision(true);
    }

    private RattachementPage choisir(UUID compte, String enTete) {
        if (enTete != null && !enTete.isBlank()) {
            try {
                return pages.findByIdAndUtilisateurId(UUID.fromString(enTete.trim()), compte)
                        .orElseThrow(AccesPageActive::introuvable);
            } catch (IllegalArgumentException malForme) {
                throw introuvable();
            }
        }
        List<RattachementPage> duCompte = pages.duCompte(compte);
        if (duCompte.isEmpty()) {
            throw new RefusPage(HttpStatus.FORBIDDEN, "DONNEES_INDISPONIBLES",
                    "Aucune page Facebook n'est encore rattachée à votre compte.");
        }
        if (duCompte.size() > 1) {
            throw new RefusPage(HttpStatus.UNPROCESSABLE_ENTITY, "PAGE_REQUISE", "Choisissez une page.");
        }
        return duCompte.get(0);
    }

    private static RefusPage introuvable() {
        return new RefusPage(HttpStatus.NOT_FOUND, "PAGE_INTROUVABLE", "Cette page est introuvable.");
    }
}
