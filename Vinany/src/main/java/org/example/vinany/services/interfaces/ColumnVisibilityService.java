package org.example.vinany.services.interfaces;

import java.util.List;
import java.util.UUID;

public interface ColumnVisibilityService {

    /**
    * Récupère les champs visibles pour un compte, une entité et un type de vue
    * 
    * @param utilisateurId Compte de la session
    * @param entityName    Nom de l'entité (ex: "donneesFacebookBrute")
    * @param componentType Type de vue ("list" ou "detail")
    * @return Choix du compte, sinon valeurs par défaut. Liste vide si aucune valeur par défaut n'existe.
    */
    List<String> getVisibleFields(UUID utilisateurId, String entityName, String componentType);

    /**
    * Enregistre les champs visibles pour ce compte uniquement
    * 
    * @param utilisateurId Compte de la session
    * @param entityName    Nom de l'entité (ex: "donneesFacebookBrute")
    * @param componentType Type de vue ("list" ou "detail")
    * @param fields        Liste des champs à afficher
    */
    void updateVisibleFields(UUID utilisateurId, String entityName, String componentType, List<String> fields);

    /** Oublie le choix du compte et renvoie les valeurs par défaut. */
    List<String> resetVisibleFields(UUID utilisateurId, String entityName, String componentType);
}
