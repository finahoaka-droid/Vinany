package org.example.vinany.services;

import jakarta.servlet.http.HttpSession;
import lombok.extern.slf4j.Slf4j;
import org.example.vinany.dto.ChoixFacebook;
import org.example.vinany.dto.PageInfo;
import org.example.vinany.dto.PermissionInfo;
import org.example.vinany.dto.ResultatPageFacebook;
import org.example.vinany.exception.CompteException;
import org.example.vinany.models.RattachementPage;
import org.example.vinany.repositories.PermissionMetaRepository;
import org.example.vinany.repositories.RattachementPageRepository;
import org.example.vinany.services.AutorisationsFacebook.Choix;
import org.example.vinany.services.AutorisationsFacebook.Demande;
import org.example.vinany.services.ConnexionMeta.Consentement;
import org.example.vinany.services.ConnexionMeta.PageAccordee;
import org.example.vinany.services.interfaces.AutorisationFacebookService;
import org.example.vinany.services.interfaces.PageService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.UUID;

/** Les appels à Meta se font hors transaction. */
@Slf4j
@Service
public class DefaultAutorisationFacebookService implements AutorisationFacebookService {

    private final ApplicationMeta application;
    private final ConnexionMeta meta;
    private final ChiffrementJetons chiffrement;
    private final PageService pageService;
    private final RattachementPageRepository pages;
    private final PermissionMetaRepository permissions;

    public DefaultAutorisationFacebookService(ApplicationMeta application, ConnexionMeta meta,
                                              ChiffrementJetons chiffrement, PageService pageService,
                                              RattachementPageRepository pages,
                                              PermissionMetaRepository permissions) {
        this.application = application;
        this.meta = meta;
        this.chiffrement = chiffrement;
        this.pageService = pageService;
        this.pages = pages;
        this.permissions = permissions;
    }

    @Override
    public boolean estDisponible() {
        return application.estConfiguree();
    }

    @Override
    public String demander(UUID compteId, HttpSession session, UUID aReconnecter) {
        if (!application.estConfiguree()) {
            throw new CompteException(HttpStatus.SERVICE_UNAVAILABLE, "FACEBOOK_NON_CONFIGURE",
                    "L'ajout via Facebook n'est pas configuré sur ce poste. Saisissez le jeton de la page.");
        }
        chiffrement.exigerDisponible();
        if (aReconnecter != null) pageService.lire(compteId, aReconnecter);
        return meta.adresseConsentement(enCours(session).demander(aReconnecter));
    }

    @Override
    public String retour(HttpSession session, String etat, String code, String erreur) {
        Demande demande = session == null ? null : enCours(session).retirer(etat);
        // Lien ancien, rejoué, ouvert dans une autre session ou fabriqué : rien n'est demandé à Meta.
        if (demande == null) return ecranDePage(null, "expiree");
        UUID cible = demande.aReconnecter();
        if (code == null || code.isBlank()) {
            return ecranDePage(cible, "access_denied".equals(erreur) ? "refusee" : "echec");
        }
        Consentement consentement;
        try {
            consentement = meta.echanger(code);
        } catch (RefusMeta e) {
            log.warn("Autorisation Facebook interrompue : {}", e.getMessage());
            return ecranDePage(cible, e.isTemporaire() ? "indisponible" : "echec");
        }
        List<PageAccordee> accordees = consentement.pages();
        if (cible != null) {
            String fbPageId = pages.findById(cible).map(RattachementPage::getFbPageId).orElse("");
            accordees = accordees.stream().filter(p -> p.fbPageId().equals(fbPageId)).toList();
        }
        if (accordees.isEmpty()) return ecranDePage(cible, cible == null ? "sans-page" : "autre-page");
        return "/pages/facebook/" + enCours(session).proposer(cible, accordees, consentement.droitsRefuses());
    }

    @Override
    public ChoixFacebook choix(UUID compteId, HttpSession session, String ref) {
        Choix c = exiger(session, ref);
        return new ChoixFacebook(c.aReconnecter(),
                c.pages().values().stream().map(p -> new ChoixFacebook.Page(p.fbPageId(), p.nom(),
                        pages.typeDeLaPage(compteId, p.fbPageId()).orElse(null), p.analyse())).toList(),
                permissions.findAllByOrderByOrdre().stream()
                        .map(p -> new PermissionInfo(p.getCode(), p.getLibelle(), !c.droitsRefuses().contains(p.getCode())))
                        .toList());
    }

    @Override
    public List<ResultatPageFacebook> confirmer(UUID compteId, HttpSession session, String ref, List<String> demandees) {
        Choix c = exiger(session, ref);
        if (!c.pages().keySet().containsAll(demandees)) {
            throw new CompteException(HttpStatus.UNPROCESSABLE_ENTITY, "PAGE_NON_PROPOSEE",
                    "Une des pages choisies ne fait pas partie de cette autorisation.");
        }
        List<ResultatPageFacebook> bilan = new ArrayList<>();
        boolean aReessayer = false;
        for (String fbPageId : new LinkedHashSet<>(demandees)) {
            PageAccordee p = c.pages().get(fbPageId);
            try {
                PageInfo page = pageService.enregistrerViaFacebook(compteId, fbPageId, p.jeton(), c.aReconnecter());
                bilan.add(new ResultatPageFacebook(fbPageId, p.nom(), page.id(), null, null));
            } catch (CompteException e) {
                aReessayer |= e.getStatut() == HttpStatus.SERVICE_UNAVAILABLE;
                bilan.add(new ResultatPageFacebook(fbPageId, p.nom(), null, e.getCode(), e.getMessage()));
            }
        }
        // Après une panne, l'utilisateur peut confirmer de nouveau sans repasser par Facebook.
        if (!aReessayer) enCours(session).oublier(ref);
        return bilan;
    }

    @Override
    public void abandonner(HttpSession session, String ref) {
        enCours(session).oublier(ref);
    }

    private static Choix exiger(HttpSession session, String ref) {
        Choix c = enCours(session).lire(ref);
        if (c == null) {
            throw new CompteException(HttpStatus.NOT_FOUND, "AUTORISATION_INTROUVABLE",
                    "Cette autorisation a expiré ou a déjà servi. Recommencez depuis « Mes pages ».");
        }
        return c;
    }

    private static AutorisationsFacebook enCours(HttpSession session) {
        synchronized (session) {
            Object existantes = session.getAttribute(AutorisationsFacebook.ATTRIBUT);
            if (existantes instanceof AutorisationsFacebook a) return a;
            AutorisationsFacebook nouvelles = new AutorisationsFacebook(Clock.systemUTC());
            session.setAttribute(AutorisationsFacebook.ATTRIBUT, nouvelles);
            return nouvelles;
        }
    }

    private static String ecranDePage(UUID page, String raison) {
        return (page == null ? "/pages" : "/pages/" + page) + "?facebook=" + raison;
    }
}
