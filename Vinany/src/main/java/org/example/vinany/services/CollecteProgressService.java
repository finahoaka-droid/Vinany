package org.example.vinany.services;

import org.example.vinany.dto.CollecteProgression;
import org.example.vinany.dto.CollecteResultat;
import org.springframework.stereotype.Service;

/**
 * Service gérant l'état en temps réel de la collecte Facebook.
 * Thread-safe pour permettre la mise à jour par le thread de collecte
 * et la consultation simultanée par les requêtes HTTP de polling du frontend.
 */
@Service
public class CollecteProgressService {

    private final CollecteProgression progression = new CollecteProgression();

    public synchronized void demarrer(String since, String until) {
        progression.setEnCours(true);
        progression.setSince(since);
        progression.setUntil(until);
        progression.setTotal(0);
        progression.setActuel(0);
        progression.setPourcentage(0.0);
        progression.setEtape("RECUPERATION_POSTS");
        progression.setMessage("Récupération de la liste des publications depuis Facebook Graph API...");
        progression.setResultat(null);
        progression.setErreur(null);
        progression.setDebutTimestamp(System.currentTimeMillis());
        progression.setFinTimestamp(0);
    }

    public synchronized void setEtape(String etape, String message) {
        progression.setEtape(etape);
        progression.setMessage(message);
    }

    public synchronized void setTotal(int total) {
        progression.setTotal(total);
        progression.setActuel(0);
        progression.setPourcentage(0.0);
        progression.setEtape("TRAITEMENT_POSTS");
        progression.setMessage(String.format("0/%d publications traitées", total));
    }

    public synchronized void mettreAJour(int actuel, int total, String message) {
        progression.setActuel(actuel);
        progression.setTotal(total);
        double pct = total > 0 ? ((double) actuel / (double) total) * 100.0 : 0.0;
        progression.setPourcentage(Math.round(pct * 10.0) / 10.0);
        progression.setEtape("TRAITEMENT_POSTS");
        progression.setMessage(message != null ? message : String.format("%d/%d publications", actuel, total));
    }

    public synchronized void terminer(CollecteResultat resultat) {
        progression.setEnCours(false);
        progression.setEtape("TERMINE");
        progression.setMessage("Collecte terminée avec succès !");
        progression.setResultat(resultat);
        progression.setErreur(null);
        progression.setFinTimestamp(System.currentTimeMillis());
        if (progression.getTotal() > 0) {
            progression.setActuel(progression.getTotal());
            progression.setPourcentage(100.0);
        }
    }

    public synchronized void echouer(String erreur) {
        progression.setEnCours(false);
        progression.setEtape("ERREUR");
        progression.setMessage("Erreur lors de la collecte : " + erreur);
        progression.setErreur(erreur);
        progression.setFinTimestamp(System.currentTimeMillis());
    }

    public synchronized void reinitialiser() {
        progression.setEnCours(false);
        progression.setTotal(0);
        progression.setActuel(0);
        progression.setPourcentage(0.0);
        progression.setEtape("EN_ATTENTE");
        progression.setMessage("Prêt à démarrer la collecte");
        progression.setResultat(null);
        progression.setErreur(null);
        progression.setDebutTimestamp(0);
        progression.setFinTimestamp(0);
    }

    public synchronized CollecteProgression getProgression() {
        CollecteProgression copy = new CollecteProgression();
        copy.setEnCours(progression.isEnCours());
        copy.setTotal(progression.getTotal());
        copy.setActuel(progression.getActuel());
        copy.setPourcentage(progression.getPourcentage());
        copy.setEtape(progression.getEtape());
        copy.setMessage(progression.getMessage());
        copy.setSince(progression.getSince());
        copy.setUntil(progression.getUntil());
        copy.setResultat(progression.getResultat());
        copy.setErreur(progression.getErreur());
        copy.setDebutTimestamp(progression.getDebutTimestamp());
        copy.setFinTimestamp(progression.getFinTimestamp());
        return copy;
    }
}

