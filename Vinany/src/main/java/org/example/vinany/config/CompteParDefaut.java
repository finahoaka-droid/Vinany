package org.example.vinany.config;

import lombok.extern.slf4j.Slf4j;
import org.example.vinany.exception.CompteException;
import org.example.vinany.repositories.UtilisateurRepository;
import org.example.vinany.services.interfaces.CompteService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Component;

import java.net.InetAddress;

/**
 * Crée au démarrage le compte du pilote, admin / vinany, s'il n'existe pas. Un compte existant n'est pas modifié.
 * Ce mot de passe est public : le compte n'est créé que si l'API écoute sur ce poste uniquement.
 */
@Slf4j
@Component
public class CompteParDefaut implements ApplicationRunner {

    public static final String IDENTIFIANT = "admin";
    /** Plus court que le minimum de l'inscription, par choix pour le pilote. */
    public static final String MOT_DE_PASSE = "vinany";

    private final UtilisateurRepository utilisateurs;
    private final CompteService comptes;
    private final InetAddress ecoute;

    public CompteParDefaut(UtilisateurRepository utilisateurs, CompteService comptes,
                           @Value("${server.address}") InetAddress ecoute) {
        this.utilisateurs = utilisateurs;
        this.comptes = comptes;
        this.ecoute = ecoute;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!ecoute.isLoopbackAddress()) return;
        try {
            if (!utilisateurs.existsByIdentifiant(IDENTIFIANT)) comptes.inscrire(IDENTIFIANT, MOT_DE_PASSE);
        } catch (CompteException | DataAccessException e) {
            log.warn("Compte par défaut non créé : {}", e.getClass().getSimpleName());
        }
    }
}
