package org.example.vinany.services;

import org.example.vinany.services.ConnexionMeta.PageAccordee;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Autorisations Facebook en cours d'une session, jetons compris. Rien n'est écrit en base ni sur le disque :
 * tout disparaît après confirmation, après dix minutes ou avec la session.
 */
class AutorisationsFacebook {

    static final String ATTRIBUT = AutorisationsFacebook.class.getName();
    static final Duration DUREE = Duration.ofMinutes(10);
    /** Un essai par onglet. Au-delà, le plus ancien est abandonné. */
    static final int MAX = 5;

    private static final SecureRandom HASARD = new SecureRandom();

    /** Consentement demandé, dont le retour est attendu. aReconnecter : page visée, ou null pour un ajout. */
    record Demande(UUID aReconnecter, Instant fin) {
    }

    /** Pages accordées, en attente du choix de l'utilisateur. */
    record Choix(UUID aReconnecter, Map<String, PageAccordee> pages, List<String> droitsRefuses, Instant fin) {
    }

    private final Clock horloge;
    private final Map<String, Demande> demandes = new LinkedHashMap<>();
    private final Map<String, Choix> choix = new LinkedHashMap<>();

    AutorisationsFacebook(Clock horloge) {
        this.horloge = horloge;
    }

    /** @return valeur state à faire revenir de Meta */
    synchronized String demander(UUID aReconnecter) {
        purger();
        String etat = aleatoire();
        demandes.put(etat, new Demande(aReconnecter, horloge.instant().plus(DUREE)));
        limiter(demandes);
        return etat;
    }

    /** Une valeur state ne sert qu'une fois. Renvoie null si elle est inconnue, déjà utilisée ou expirée. */
    synchronized Demande retirer(String etat) {
        purger();
        return etat == null ? null : demandes.remove(etat);
    }

    synchronized String proposer(UUID aReconnecter, List<PageAccordee> pages, List<String> droitsRefuses) {
        purger();
        Map<String, PageAccordee> parId = new LinkedHashMap<>();
        pages.forEach(p -> parId.put(p.fbPageId(), p));
        String ref = aleatoire();
        choix.put(ref, new Choix(aReconnecter, parId, droitsRefuses, horloge.instant().plus(DUREE)));
        limiter(choix);
        return ref;
    }

    synchronized Choix lire(String ref) {
        purger();
        return choix.get(ref);
    }

    synchronized void oublier(String ref) {
        choix.remove(ref);
    }

    private void purger() {
        Instant maintenant = horloge.instant();
        demandes.values().removeIf(d -> !maintenant.isBefore(d.fin()));
        choix.values().removeIf(c -> !maintenant.isBefore(c.fin()));
    }

    private static void limiter(Map<String, ?> entrees) {
        while (entrees.size() > MAX) entrees.remove(entrees.keySet().iterator().next());
    }

    private static String aleatoire() {
        byte[] octets = new byte[32];
        HASARD.nextBytes(octets);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(octets);
    }
}
