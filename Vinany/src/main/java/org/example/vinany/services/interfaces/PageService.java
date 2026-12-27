package org.example.vinany.services.interfaces;

import org.example.vinany.dto.PageActive;
import org.example.vinany.dto.PageInfo;
import org.example.vinany.services.AccesPage;

import java.util.List;
import java.util.UUID;

/** Pages Facebook d'un compte. Une page d'un autre compte est traitée comme inconnue. */
public interface PageService {

    /** Pages du compte, la dernière utilisée en premier. */
    List<PageInfo> lister(UUID compteId);

    PageInfo lire(UUID compteId, UUID pageId);

    /** Vérifie le jeton auprès de Meta puis enregistre la page. Une page connue sans jeton garde son historique. */
    PageInfo ajouter(UUID compteId, String fbPageId, String jeton);

    PageInfo renommer(UUID compteId, UUID pageId, String alias);

    /** Enregistre ou remplace le jeton, seulement s'il appartient à cette page. */
    PageInfo enregistrerJeton(UUID compteId, UUID pageId, String jeton);

    /** Efface le jeton. Les publications et les modèles restent. */
    PageInfo oublierJeton(UUID compteId, UUID pageId);

    /** Interroge Meta avec le jeton enregistré et note le résultat. */
    PageInfo verifier(UUID compteId, UUID pageId);

    void activer(UUID compteId, UUID pageId);

    /** Supprime une page sans historique. */
    void supprimer(UUID compteId, UUID pageId);

    /** Supprime toutes les pages du compte, ou aucune si l'une d'elles possède un historique. */
    void supprimerToutes(UUID compteId);

    /** Jeton en clair, pour une opération en cours seulement. */
    AccesPage acces(PageActive page);

    /** Reprend le jeton conservé en clair par l'ancienne version et efface ce dernier. Renvoie le nom de la page. */
    String reprendreAncienJeton(String identifiant);

    /** Rechiffre avec la clé active les jetons qui utilisent une ancienne clé. Renvoie leur nombre. */
    int rechiffrerJetons();
}
