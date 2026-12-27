package org.example.vinany.services.interfaces;

import jakarta.servlet.http.HttpSession;
import org.example.vinany.dto.ChoixFacebook;
import org.example.vinany.dto.ResultatPageFacebook;

import java.util.List;
import java.util.UUID;

/** Ajout ou reconnexion d'une page par le consentement Facebook. Le compte Vinany connecté ne change pas. */
public interface AutorisationFacebookService {

    boolean estDisponible();

    /**
     * Prépare un consentement lié à cette session.
     *
     * @param aReconnecter page dont le jeton doit être remplacé, ou null pour un ajout
     * @return adresse à ouvrir chez Meta
     */
    String demander(UUID compteId, HttpSession session, UUID aReconnecter);

    /**
     * Traite le retour de Meta.
     *
     * @param session session du navigateur, ou null
     * @return écran de l'interface à ouvrir, sans code ni jeton
     */
    String retour(HttpSession session, String etat, String code, String erreur);

    ChoixFacebook choix(UUID compteId, HttpSession session, String ref);

    /** Vérifie et enregistre chaque page séparément : un refus ne bloque pas les autres. */
    List<ResultatPageFacebook> confirmer(UUID compteId, HttpSession session, String ref, List<String> pages);

    void abandonner(HttpSession session, String ref);
}
