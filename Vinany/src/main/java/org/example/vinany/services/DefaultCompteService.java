package org.example.vinany.services;

import lombok.extern.slf4j.Slf4j;
import org.example.vinany.dto.CompteInfo;
import org.example.vinany.dto.InscriptionRequest;
import org.example.vinany.exception.CompteException;
import org.example.vinany.exception.ResourceNotFoundException;
import org.example.vinany.models.Utilisateur;
import org.example.vinany.repositories.PreferenceColonnesRepository;
import org.example.vinany.repositories.UtilisateurRepository;
import org.example.vinany.services.interfaces.CompteService;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.OffsetDateTime;
import java.util.UUID;

@Slf4j
@Service
public class DefaultCompteService implements CompteService {

    /** Sans caractères ambigus (0/O, 1/l/I) : le mot de passe provisoire se recopie à la main. */
    private static final String ALPHABET = "abcdefghijkmnpqrstuvwxyzABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final int LONGUEUR_PROVISOIRE = 16;

    private final UtilisateurRepository utilisateurs;
    private final PreferenceColonnesRepository preferences;
    private final PasswordEncoder encodeur;
    private final LimiteurTentatives limiteur;
    private final SecureRandom alea = new SecureRandom();
    /** Vérifiée quand le compte n'existe pas, pour que la réponse prenne le même temps. */
    private final String empreinteLeurre;

    public DefaultCompteService(UtilisateurRepository utilisateurs,
                                PreferenceColonnesRepository preferences,
                                PasswordEncoder encodeur,
                                LimiteurTentatives limiteur) {
        this.utilisateurs = utilisateurs;
        this.preferences = preferences;
        this.encodeur = encodeur;
        this.limiteur = limiteur;
        this.empreinteLeurre = encodeur.encode(motDePasseAleatoire());
    }

    @Override
    @Transactional
    public Utilisateur inscrire(String identifiant, String motDePasse) {
        if (utilisateurs.existsByIdentifiant(identifiant)) {
            throw identifiantPris();
        }
        Utilisateur u = new Utilisateur();
        u.setIdentifiant(identifiant);
        u.setEmpreinteMotDePasse(encodeur.encode(motDePasse));
        u.setDateDerniereConnexion(OffsetDateTime.now());
        try {
            utilisateurs.saveAndFlush(u);
        } catch (DataIntegrityViolationException doublonSimultane) {
            throw identifiantPris();
        }
        log.info("Compte créé : {}", u.getId());
        return u;
    }

    @Override
    @Transactional
    public Utilisateur authentifier(String identifiant, String motDePasse, String adresse) {
        limiteur.verifier(identifiant, adresse);
        Utilisateur u = utilisateurs.findByIdentifiant(identifiant).orElse(null);
        boolean utilisable = u != null && u.estActif() && u.getEmpreinteMotDePasse() != null;
        boolean correct = encodeur.matches(motDePasse, utilisable ? u.getEmpreinteMotDePasse() : empreinteLeurre);
        if (!utilisable || !correct) {
            limiteur.noterEchec(identifiant, adresse);
            log.warn("Connexion refusée{}", u == null ? "" : " : compte " + u.getId());
            throw new CompteException(HttpStatus.UNAUTHORIZED, "IDENTIFIANTS_INVALIDES",
                    "Identifiant ou mot de passe incorrect.");
        }
        limiteur.noterReussite(identifiant, adresse);
        utilisateurs.noterConnexion(u.getId(), OffsetDateTime.now());
        log.info("Connexion : {}", u.getId());
        return u;
    }

    @Override
    @Transactional(readOnly = true)
    public CompteInfo lire(UUID id) {
        Utilisateur u = utilisateurs.findById(id).orElseThrow(DefaultCompteService::compteInconnu);
        return new CompteInfo(u.getId(), u.getIdentifiant(), u.isMotDePasseAChanger(),
                !u.isMotDePasseAChanger() && utilisateurs.possedeUnePage(id));
    }

    @Override
    @Transactional
    public Utilisateur changerMotDePasse(UUID id, String ancien, String nouveau) {
        Utilisateur u = utilisateurs.verrouiller(id).orElseThrow(DefaultCompteService::compteInconnu);
        verifierMotDePasse(u, ancien);
        if (ancien.equals(nouveau)) {
            throw new CompteException(HttpStatus.UNPROCESSABLE_ENTITY, "MOT_DE_PASSE_IDENTIQUE",
                    "Le nouveau mot de passe doit être différent de l'actuel.");
        }
        u.setEmpreinteMotDePasse(encodeur.encode(nouveau));
        u.setMotDePasseAChanger(false);
        u.setVersionSecurite(u.getVersionSecurite() + 1);
        log.info("Mot de passe changé : {}", id);
        return u;
    }

    @Override
    @Transactional
    public void supprimer(UUID id, String motDePasse) {
        Utilisateur u = utilisateurs.verrouiller(id).orElseThrow(DefaultCompteService::compteInconnu);
        verifierMotDePasse(u, motDePasse);
        if (utilisateurs.possedeUnePage(id)) {
            throw new CompteException(HttpStatus.CONFLICT, "COMPTE_AVEC_DONNEES",
                    "Ce compte possède encore des données Facebook. Leur suppression n'est pas disponible pour l'instant.");
        }
        preferences.supprimerDuCompte(id);
        utilisateurs.delete(u);
        log.info("Compte supprimé : {}", id);
    }

    @Override
    @Transactional
    public String reinitialiserMotDePasse(String identifiant) {
        Utilisateur u = utilisateurs.findByIdentifiant(InscriptionRequest.normaliser(identifiant))
                .flatMap(trouve -> utilisateurs.verrouiller(trouve.getId()))
                .orElseThrow(DefaultCompteService::compteInconnu);
        if (u.getEmpreinteMotDePasse() == null) {
            u.setStatutCode(Utilisateur.ACTIF);
        }
        String provisoire = motDePasseAleatoire();
        u.setEmpreinteMotDePasse(encodeur.encode(provisoire));
        u.setMotDePasseAChanger(true);
        u.setVersionSecurite(u.getVersionSecurite() + 1);
        log.info("Mot de passe réinitialisé : {}", u.getId());
        return provisoire;
    }

    /** Une session ouverte ne doit pas permettre d'essayer des mots de passe sans limite. */
    private void verifierMotDePasse(Utilisateur u, String motDePasse) {
        String cle = u.getId().toString();
        limiteur.verifier(cle, cle);
        if (!encodeur.matches(motDePasse, u.getEmpreinteMotDePasse())) {
            limiteur.noterEchec(cle, cle);
            throw new CompteException(HttpStatus.UNPROCESSABLE_ENTITY, "MOT_DE_PASSE_INCORRECT",
                    "Le mot de passe actuel est incorrect.");
        }
        limiteur.noterReussite(cle, cle);
    }

    private String motDePasseAleatoire() {
        StringBuilder s = new StringBuilder(LONGUEUR_PROVISOIRE);
        for (int i = 0; i < LONGUEUR_PROVISOIRE; i++) {
            s.append(ALPHABET.charAt(alea.nextInt(ALPHABET.length())));
        }
        return s.toString();
    }

    private static CompteException identifiantPris() {
        return new CompteException(HttpStatus.CONFLICT, "IDENTIFIANT_DEJA_UTILISE", "Cet identifiant est déjà utilisé.");
    }

    private static ResourceNotFoundException compteInconnu() {
        return new ResourceNotFoundException("Compte introuvable.");
    }
}
