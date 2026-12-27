package org.example.vinany.services;

import lombok.extern.slf4j.Slf4j;
import org.example.vinany.dto.AccesInfo;
import org.example.vinany.dto.InscriptionRequest;
import org.example.vinany.dto.PageActive;
import org.example.vinany.dto.PageInfo;
import org.example.vinany.dto.PermissionInfo;
import org.example.vinany.exception.CompteException;
import org.example.vinany.exception.ResourceNotFoundException;
import org.example.vinany.models.AccesFacebook;
import org.example.vinany.models.ConfigurationFacebook;
import org.example.vinany.models.EtatAcces;
import org.example.vinany.models.RattachementPage;
import org.example.vinany.models.TypeRattachement;
import org.example.vinany.models.Utilisateur;
import org.example.vinany.repositories.AccesFacebookRepository;
import org.example.vinany.repositories.ConfigurationFacebookRepository;
import org.example.vinany.repositories.DonneesFacebookBruteRepository;
import org.example.vinany.repositories.EtatAccesRepository;
import org.example.vinany.repositories.ModelesClassificationFacebookRepository;
import org.example.vinany.repositories.PermissionMetaRepository;
import org.example.vinany.repositories.RattachementPageRepository;
import org.example.vinany.repositories.TypeRattachementRepository;
import org.example.vinany.repositories.UtilisateurRepository;
import org.example.vinany.services.FacebookGraphApiService.Verdict;
import org.example.vinany.services.FacebookGraphApiService.Verification;
import org.example.vinany.services.interfaces.PageService;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.OffsetDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/** Les appels à Meta se font toujours hors transaction, pour ne pas garder de verrou pendant l'attente. */
@Slf4j
@Service
public class DefaultPageService implements PageService {

    private final RattachementPageRepository pages;
    private final AccesFacebookRepository acces;
    private final TypeRattachementRepository types;
    private final EtatAccesRepository etats;
    private final PermissionMetaRepository permissions;
    private final ConfigurationFacebookRepository anciennesConfigurations;
    private final UtilisateurRepository utilisateurs;
    private final DonneesFacebookBruteRepository brutes;
    private final ModelesClassificationFacebookRepository modeles;
    private final ExecutionService executions;
    private final FichiersPage fichiers;
    private final ChiffrementJetons chiffrement;
    private final FacebookGraphApiService graphApi;
    private final ConnexionMeta connexionMeta;
    private final TransactionTemplate transaction;

    public DefaultPageService(RattachementPageRepository pages,
                              AccesFacebookRepository acces,
                              TypeRattachementRepository types,
                              EtatAccesRepository etats,
                              PermissionMetaRepository permissions,
                              ConfigurationFacebookRepository anciennesConfigurations,
                              UtilisateurRepository utilisateurs,
                              DonneesFacebookBruteRepository brutes,
                              ModelesClassificationFacebookRepository modeles,
                              ExecutionService executions,
                              FichiersPage fichiers,
                              ChiffrementJetons chiffrement,
                              FacebookGraphApiService graphApi,
                              ConnexionMeta connexionMeta,
                              PlatformTransactionManager transactions) {
        this.pages = pages;
        this.acces = acces;
        this.types = types;
        this.etats = etats;
        this.permissions = permissions;
        this.anciennesConfigurations = anciennesConfigurations;
        this.utilisateurs = utilisateurs;
        this.brutes = brutes;
        this.modeles = modeles;
        this.executions = executions;
        this.fichiers = fichiers;
        this.chiffrement = chiffrement;
        this.graphApi = graphApi;
        this.connexionMeta = connexionMeta;
        this.transaction = new TransactionTemplate(transactions);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PageInfo> lister(UUID compteId) {
        return pages.duCompte(compteId).stream().map(this::decrire).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public PageInfo lire(UUID compteId, UUID pageId) {
        return decrire(pages.findByIdAndUtilisateurId(pageId, compteId).orElseThrow(DefaultPageService::introuvable));
    }

    @Override
    public PageInfo ajouter(UUID compteId, String fbPageId, String jeton) {
        chiffrement.exigerDisponible();
        if (TypeRattachement.ENREGISTREE.equals(pages.typeDeLaPage(compteId, fbPageId).orElse(null))) {
            throw dejaEnregistree();
        }
        AccesPage acces = new AccesPage(fbPageId, jeton);
        String nom = exigerJetonDeLaPage(acces);
        DiagnosticJeton diagnostic = diagnosticPossible(acces);
        return transaction.execute(t -> {
            RattachementPage page = pages.verrouillerPage(compteId, fbPageId).orElse(null);
            if (page == null) {
                page = creer(compteId, fbPageId);
            } else if (TypeRattachement.ENREGISTREE.equals(page.getTypeCode())) {
                throw dejaEnregistree();
            }
            conserverJeton(page, nom, jeton, diagnostic);
            log.info("Page ajoutée : {}", page.getId());
            return decrire(page);
        });
    }

    @Override
    public PageInfo enregistrerViaFacebook(UUID compteId, String fbPageId, String jeton, UUID aReconnecter) {
        chiffrement.exigerDisponible();
        AccesPage acces = new AccesPage(fbPageId, jeton);
        String nom = exigerJetonDeLaPage(acces);
        DiagnosticJeton diagnostic = exigerDiagnosticComplet(acces);
        return transaction.execute(t -> {
            RattachementPage page = pages.verrouillerPage(compteId, fbPageId).orElse(null);
            if (aReconnecter != null && (page == null || !page.getId().equals(aReconnecter))) throw introuvable();
            if (page == null) page = creer(compteId, fbPageId);
            conserverJeton(page, nom, jeton, diagnostic);
            log.info("Page enregistrée via Facebook : {}", page.getId());
            return decrire(page);
        });
    }

    @Override
    public PageActive ouvrirPourCollecte(UUID compteId, String fbPageId, String jeton, boolean enregistrer) {
        if (enregistrer) chiffrement.exigerDisponible();
        AccesPage acces = new AccesPage(fbPageId, jeton);
        String nom = exigerJetonDeLaPage(acces);
        DiagnosticJeton diagnostic = enregistrer ? diagnosticPossible(acces) : DiagnosticJeton.ABSENT;
        return transaction.execute(t -> {
            RattachementPage page = pages.verrouillerPage(compteId, fbPageId)
                    .orElseGet(() -> creer(compteId, fbPageId));
            if (enregistrer) {
                conserverJeton(page, nom, jeton, diagnostic);
            } else if (nom != null) {
                page.setNomOfficiel(nom);
            }
            page.setDateDerniereUtilisation(OffsetDateTime.now());
            return new PageActive(page.getId(), compteId, fbPageId,
                    page.getAlias() != null ? page.getAlias() : page.getNomOfficiel());
        });
    }

    private RattachementPage creer(UUID compteId, String fbPageId) {
        RattachementPage page = new RattachementPage();
        page.setUtilisateurId(compteId);
        page.setFbPageId(fbPageId);
        try {
            return pages.saveAndFlush(page);
        } catch (DataIntegrityViolationException doubleClic) {
            throw dejaEnregistree();
        }
    }

    @Override
    @Transactional
    public PageInfo renommer(UUID compteId, UUID pageId, String alias) {
        RattachementPage page = verrouiller(compteId, pageId);
        page.setAlias(alias);
        return decrire(page);
    }

    @Override
    public PageInfo enregistrerJeton(UUID compteId, UUID pageId, String jeton) {
        chiffrement.exigerDisponible();
        String fbPageId = pages.fbPageId(pageId, compteId).orElseThrow(DefaultPageService::introuvable);
        AccesPage acces = new AccesPage(fbPageId, jeton);
        String nom = exigerJetonDeLaPage(acces);
        DiagnosticJeton diagnostic = diagnosticPossible(acces);
        return transaction.execute(t -> {
            RattachementPage page = verrouiller(compteId, pageId);
            conserverJeton(page, nom, jeton, diagnostic);
            log.info("Jeton enregistré : page {}", pageId);
            return decrire(page);
        });
    }

    @Override
    @Transactional
    public PageInfo oublierJeton(UUID compteId, UUID pageId) {
        RattachementPage page = verrouiller(compteId, pageId);
        page.setTypeCode(TypeRattachement.NON_ENREGISTREE);
        effacerAcces(pageId);
        effacerAncienJeton(page);
        log.info("Jeton oublié : page {}", pageId);
        return decrire(page);
    }

    @Override
    public PageInfo verifier(UUID compteId, UUID pageId) {
        String fbPageId = pages.fbPageId(pageId, compteId).orElseThrow(DefaultPageService::introuvable);
        AccesFacebook enregistre = acces.findById(pageId).orElseThrow(DefaultPageService::jetonRequis);
        byte[] nonce = enregistre.getNonce();
        AccesPage controle = new AccesPage(fbPageId, dechiffrer(enregistre));
        Verification v = graphApi.verifier(controle);
        DiagnosticJeton diagnostic = v.verdict() == Verdict.VALIDE ? diagnosticComplet(controle) : DiagnosticJeton.ABSENT;
        String etat = switch (v.verdict()) {
            case VALIDE -> etat(diagnostic);
            case EXPIRE -> EtatAcces.EXPIRE;
            case DROIT_MANQUANT -> EtatAcces.DROIT_MANQUANT;
            case REVOQUE, AUTRE_PAGE -> EtatAcces.REVOQUE;
            case INDISPONIBLE -> throw controleIncomplet();
        };
        return transaction.execute(t -> {
            verrouiller(compteId, pageId);
            // Un refus garde les dernières échéances connues : elles expliquent souvent ce refus.
            if (acces.noterControle(pageId, nonce, etat, v.codeErreur(), OffsetDateTime.now()) == 1
                    && v.verdict() == Verdict.VALIDE) {
                acces.noterDiagnostic(pageId, diagnostic.application(),
                        diagnostic.emission(),
                        diagnostic.expiration(),
                        diagnostic.finDonnees());
                noterDroits(pageId, diagnostic);
            }
            RattachementPage page = verrouiller(compteId, pageId);
            if (v.verdict() == Verdict.VALIDE && v.nom() != null) page.setNomOfficiel(v.nom());
            return decrire(page);
        });
    }

    @Override
    @Transactional
    public void activer(UUID compteId, UUID pageId) {
        if (pages.noterUtilisation(pageId, compteId, OffsetDateTime.now()) == 0) throw introuvable();
    }

    @Override
    @Transactional
    public void supprimer(UUID compteId, UUID pageId) {
        effacer(verrouiller(compteId, pageId));
    }

    @Override
    @Transactional
    public void supprimerToutes(UUID compteId) {
        for (RattachementPage p : pages.duCompte(compteId)) effacer(verrouiller(compteId, p.getId()));
    }

    @Override
    @Transactional(readOnly = true)
    public AccesPage acces(PageActive page) {
        return new AccesPage(page.fbPageId(),
                dechiffrer(acces.findById(page.id()).orElseThrow(DefaultPageService::jetonRequis)));
    }

    @Override
    public String reprendreAncienJeton(String identifiant) {
        chiffrement.exigerDisponible();
        ConfigurationFacebook ancienne = anciennesConfigurations.findById(ConfigurationFacebook.ID_UNIQUE)
                .orElseThrow(() -> new ResourceNotFoundException("Aucun jeton en clair n'est enregistré."));
        UUID compteId = utilisateurs.findByIdentifiant(InscriptionRequest.normaliser(identifiant))
                .map(Utilisateur::getId)
                .orElseThrow(() -> new ResourceNotFoundException("Aucun compte ne porte cet identifiant."));
        String fbPageId = ancienne.getPageId();
        String jeton = ancienne.getAccessToken();
        if (pages.typeDeLaPage(compteId, fbPageId).isEmpty()) {
            throw new ResourceNotFoundException("La page de l'ancienne configuration n'est pas rattachée à ce compte.");
        }
        AccesPage acces = new AccesPage(fbPageId, jeton);
        String nom = exigerJetonDeLaPage(acces);
        DiagnosticJeton diagnostic = diagnosticPossible(acces);
        return transaction.execute(t -> {
            RattachementPage page = pages.verrouillerPage(compteId, fbPageId)
                    .orElseThrow(DefaultPageService::introuvable);
            conserverJeton(page, nom, jeton, diagnostic);
            anciennesConfigurations.deleteById(ConfigurationFacebook.ID_UNIQUE);
            log.info("Ancien jeton repris : page {}", page.getId());
            return page.getNomOfficiel();
        });
    }

    @Override
    @Transactional
    public int rechiffrerJetons() {
        chiffrement.exigerDisponible();
        int total = 0;
        for (AccesFacebook a : acces.findAll()) {
            if (chiffrement.cleActive().equals(a.getVersionCle())) continue;
            ChiffrementJetons.JetonChiffre nouveau = chiffrement.chiffrer(dechiffrer(a), a.getRattachementId());
            total += acces.rechiffrer(a.getRattachementId(), a.getNonce(),
                    nouveau.contenu(), nouveau.nonce(), nouveau.versionCle());
        }
        return total;
    }

    /** Remplace le jeton d'une page verrouillée, après l'accord de Meta. */
    private void conserverJeton(RattachementPage page, String nom, String jeton, DiagnosticJeton diagnostic) {
        if (nom != null) page.setNomOfficiel(nom);
        page.setTypeCode(TypeRattachement.ENREGISTREE);
        ChiffrementJetons.JetonChiffre chiffre = chiffrement.chiffrer(jeton, page.getId());
        AccesFacebook a = acces.findById(page.getId()).orElseGet(AccesFacebook::new);
        a.setRattachementId(page.getId());
        a.setJetonChiffre(chiffre.contenu());
        a.setNonce(chiffre.nonce());
        a.setVersionCle(chiffre.versionCle());
        a.setEtatCode(etat(diagnostic));
        a.setCodeErreur(null);
        a.setDateControle(OffsetDateTime.now());
        a.setApplicationMeta(diagnostic.application());
        a.setDateEmission(diagnostic.emission());
        a.setDateExpiration(diagnostic.expiration());
        a.setDateFinDonnees(diagnostic.finDonnees());
        acces.saveAndFlush(a);
        noterDroits(page.getId(), diagnostic);
        effacerAncienJeton(page);
    }

    private void noterDroits(UUID pageId, DiagnosticJeton diagnostic) {
        acces.supprimerPermissions(pageId);
        if (!diagnostic.droits().isEmpty()) {
            acces.ajouterPermissions(pageId, diagnostic.droits());
        }
    }

    /** Sans diagnostic, seule l'identité de la page est confirmée. */
    private static String etat(DiagnosticJeton d) {
        if (d.estAbsent()) return EtatAcces.PARTIEL;
        if (!d.valide()) return EtatAcces.REVOQUE;
        return d.droits().containsAll(ConnexionMeta.PERMISSIONS_COLLECTE) ? EtatAcces.VALIDE : EtatAcces.DROIT_MANQUANT;
    }

    /** Une panne n'empêche pas d'enregistrer un jeton dont l'identité est confirmée. */
    private DiagnosticJeton diagnosticPossible(AccesPage acces) {
        try {
            return connexionMeta.diagnostiquer(acces);
        } catch (RefusMeta e) {
            return DiagnosticJeton.ABSENT;
        }
    }

    private DiagnosticJeton diagnosticComplet(AccesPage acces) {
        try {
            return connexionMeta.diagnostiquer(acces);
        } catch (RefusMeta e) {
            throw controleIncomplet();
        }
    }

    /** Un jeton obtenu via Facebook remplace l'ancien seulement si tous les droits de lecture sont là. */
    private DiagnosticJeton exigerDiagnosticComplet(AccesPage acces) {
        DiagnosticJeton d = diagnosticComplet(acces);
        if (!d.valide() || !connexionMeta.estDeLApplication(d)) {
            throw jetonRefuse("JETON_REFUSE", "Meta n'a pas confirmé l'accès à cette page. Recommencez l'autorisation.");
        }
        Set<String> manquants = new HashSet<>(ConnexionMeta.PERMISSIONS_COLLECTE);
        manquants.removeAll(d.droits());
        if (!manquants.isEmpty()) {
            throw jetonRefuse("JETON_SANS_DROIT", "Droit manquant pour cette page : "
                    + permissions.findAllByOrderByOrdre().stream().filter(p -> manquants.contains(p.getCode()))
                    .map(p -> p.getLibelle().toLowerCase()).collect(Collectors.joining(", "))
                    + ". Recommencez l'autorisation et accordez-le.");
        }
        return d;
    }

    /** L'ancienne version gardait en clair le jeton de la page reprise. Seule cette page peut l'effacer. */
    private void effacerAncienJeton(RattachementPage page) {
        anciennesConfigurations.findById(ConfigurationFacebook.ID_UNIQUE)
                .filter(c -> c.getPageId().equals(page.getFbPageId()) && pages.estReprise(page.getId()))
                .ifPresent(anciennesConfigurations::delete);
    }

    private void effacerAcces(UUID pageId) {
        acces.supprimerPermissions(pageId);
        acces.findById(pageId).ifPresent(a -> {
            acces.delete(a);
            acces.flush();
        });
    }

    /** Efface une page verrouillée. Les données d'un autre compte sur la même page Facebook restent. */
    private void effacer(RattachementPage page) {
        UUID id = page.getId();
        executions.exigerAucune(id);
        effacerAncienJeton(page);
        effacerAcces(id);
        pages.effacerModeles(id);
        pages.effacerEncodees(id);
        pages.effacerBrutes(id);
        pages.effacerArtefacts(id);
        pages.effacerExecutions(id);
        pages.delete(page);
        pages.flush();
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                fichiers.supprimer(id);
                log.info("Page supprimée : {}", id);
            }
        });
    }

    private String dechiffrer(AccesFacebook a) {
        return chiffrement.dechiffrer(
                new ChiffrementJetons.JetonChiffre(a.getJetonChiffre(), a.getNonce(), a.getVersionCle()),
                a.getRattachementId());
    }

    /** Renvoie le nom officiel de la page. */
    private String exigerJetonDeLaPage(AccesPage acces) {
        Verification v = graphApi.verifier(acces);
        return switch (v.verdict()) {
            case VALIDE -> v.nom();
            case AUTRE_PAGE -> throw jetonRefuse("JETON_AUTRE_PAGE", "Ce jeton n'est pas celui de cette page"
                    + (v.nom() == null ? "." : " : il appartient à « " + v.nom() + " ».")
                    + " Copiez l'access_token placé à côté de l'identifiant de la page.");
            case EXPIRE -> throw jetonRefuse("JETON_EXPIRE", "Ce jeton a expiré. Générez-en un nouveau.");
            case REVOQUE -> throw jetonRefuse("JETON_REFUSE",
                    "Meta refuse ce jeton. Vérifiez qu'il est complet et qu'il n'a pas été révoqué.");
            case DROIT_MANQUANT -> throw jetonRefuse("JETON_SANS_DROIT",
                    "Ce jeton n'a pas les droits nécessaires pour lire cette page.");
            case INDISPONIBLE -> throw new CompteException(HttpStatus.SERVICE_UNAVAILABLE, "META_INDISPONIBLE",
                    "Meta n'a pas pu vérifier ce jeton. Rien n'a été modifié, réessayez plus tard.");
        };
    }

    private PageInfo decrire(RattachementPage p) {
        AccesInfo etat = acces.findById(p.getId()).map(a -> new AccesInfo(
                a.getEtatCode(),
                etats.findById(a.getEtatCode()).map(EtatAcces::getLibelle).orElse(a.getEtatCode()),
                a.getDateControle(), a.getDateExpiration(), a.getDateFinDonnees(), a.getDateEmission(),
                a.getApplicationMeta(), a.getApplicationMeta() == null ? List.of() : droits(p.getId()))).orElse(null);
        return new PageInfo(p.getId(), p.getFbPageId(), p.getNomOfficiel(), p.getAlias(), p.getTypeCode(),
                types.findById(p.getTypeCode()).map(TypeRattachement::getLibelle).orElse(p.getTypeCode()),
                p.getDateCreation(), p.getDateDerniereUtilisation(),
                brutes.countByRattachementId(p.getId()), modeles.countByRattachementId(p.getId()), etat);
    }

    private List<PermissionInfo> droits(UUID pageId) {
        List<String> accordes = acces.permissions(pageId);
        return permissions.findAllByOrderByOrdre().stream()
                .map(p -> new PermissionInfo(p.getCode(), p.getLibelle(), accordes.contains(p.getCode()))).toList();
    }

    private RattachementPage verrouiller(UUID compteId, UUID pageId) {
        return pages.verrouiller(pageId, compteId).orElseThrow(DefaultPageService::introuvable);
    }

    private static CompteException introuvable() {
        return new CompteException(HttpStatus.NOT_FOUND, "PAGE_INTROUVABLE", "Cette page est introuvable.");
    }

    private static CompteException controleIncomplet() {
        return new CompteException(HttpStatus.SERVICE_UNAVAILABLE, "META_INDISPONIBLE",
                "Contrôle incomplet : Meta n'a pas pu répondre. L'état précédent est conservé.");
    }

    private static CompteException dejaEnregistree() {
        return new CompteException(HttpStatus.CONFLICT, "PAGE_DEJA_ENREGISTREE",
                "Cette page est déjà enregistrée. Renouvelez son jeton depuis sa fiche.");
    }

    private static CompteException jetonRequis() {
        return new CompteException(HttpStatus.UNPROCESSABLE_ENTITY, "JETON_REQUIS",
                "Aucun jeton n'est enregistré pour cette page. Ajoutez-le depuis sa fiche.");
    }

    private static CompteException jetonRefuse(String code, String message) {
        return new CompteException(HttpStatus.UNPROCESSABLE_ENTITY, code, message);
    }
}
