package org.example.vinany.services.interfaces;

import org.example.vinany.dto.CompteInfo;
import org.example.vinany.models.Utilisateur;

import java.util.UUID;

public interface CompteService {

    /** Crée un compte actif. Refuse un identifiant déjà pris. */
    Utilisateur inscrire(String identifiant, String motDePasse);

    /** Vérifie les identifiants. Le refus ne dit pas si le compte existe. */
    Utilisateur authentifier(String identifiant, String motDePasse, String adresse);

    CompteInfo lire(UUID id);

    /** Remplace le mot de passe et ferme les autres sessions. */
    Utilisateur changerMotDePasse(UUID id, String ancien, String nouveau);

    /** Efface le compte, ses préférences, ses pages et leur historique. Refuse si une tâche est en cours. */
    void supprimer(UUID id, String motDePasse);

    /**
     * Définit un mot de passe provisoire et ferme les sessions. Réservé à la commande locale.
     * Active aussi un compte repris qui n'a jamais eu de mot de passe.
     */
    String reinitialiserMotDePasse(String identifiant);
}
