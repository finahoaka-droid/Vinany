package org.example.vinany.services;

import org.example.vinany.exception.CompteException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Compte les mots de passe refusés et impose une attente au-delà d'un seuil.
 * Gardé en mémoire : un redémarrage du serveur local remet les compteurs à zéro.
 */
@Service
public class LimiteurTentatives {

    static final int MAX_PAR_COMPTE = 5;
    static final int MAX_PAR_ADRESSE = 30;
    static final Duration ATTENTE = Duration.ofMinutes(5);
    private static final int TAILLE_MAX = 10_000;

    private record Echecs(int nombre, Instant dernier) {
    }

    private final Map<String, Echecs> echecs = new ConcurrentHashMap<>();
    private final Clock horloge;

    public LimiteurTentatives() {
        this(Clock.systemUTC());
    }

    LimiteurTentatives(Clock horloge) {
        this.horloge = horloge;
    }

    public void verifier(String compte, String adresse) {
        if (nombre(cleCompte(compte, adresse)) >= MAX_PAR_COMPTE || nombre(cleAdresse(adresse)) >= MAX_PAR_ADRESSE) {
            throw new CompteException(HttpStatus.TOO_MANY_REQUESTS, "TROP_DE_TENTATIVES",
                    "Trop de tentatives. Réessayez dans " + ATTENTE.toMinutes() + " minutes.");
        }
    }

    public void noterEchec(String compte, String adresse) {
        if (echecs.size() >= TAILLE_MAX) {
            echecs.values().removeIf(e -> expire(e));
        }
        ajouter(cleCompte(compte, adresse));
        ajouter(cleAdresse(adresse));
    }

    /** Une réussite efface les échecs du compte, pas ceux de l'adresse. */
    public void noterReussite(String compte, String adresse) {
        echecs.remove(cleCompte(compte, adresse));
    }

    private void ajouter(String cle) {
        echecs.merge(cle, new Echecs(1, horloge.instant()),
                (avant, nouveau) -> expire(avant) ? nouveau : new Echecs(avant.nombre() + 1, nouveau.dernier()));
    }

    private int nombre(String cle) {
        Echecs e = echecs.get(cle);
        return e == null || expire(e) ? 0 : e.nombre();
    }

    private boolean expire(Echecs e) {
        return !horloge.instant().isBefore(e.dernier().plus(ATTENTE));
    }

    private static String cleCompte(String compte, String adresse) {
        return "compte|" + compte + "|" + adresse;
    }

    private static String cleAdresse(String adresse) {
        return "adresse|" + adresse;
    }
}
