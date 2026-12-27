package org.example.vinany.repositories;

import jakarta.persistence.LockModeType;
import org.example.vinany.models.RattachementPage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Toute lecture demandée par un utilisateur passe par une méthode qui porte aussi son compte. */
public interface RattachementPageRepository extends JpaRepository<RattachementPage, UUID> {

    /** La première est la page à ouvrir par défaut. */
    @Query("SELECT r FROM RattachementPage r WHERE r.utilisateurId = :compte "
            + "ORDER BY r.dateDerniereUtilisation DESC NULLS LAST, r.dateCreation")
    List<RattachementPage> duCompte(@Param("compte") UUID compte);

    Optional<RattachementPage> findByIdAndUtilisateurId(UUID id, UUID utilisateurId);

    /** Lecture sans charger l'entité, pour ne pas la garder périmée pendant un appel à Meta. */
    @Query("SELECT r.fbPageId FROM RattachementPage r WHERE r.id = :id AND r.utilisateurId = :compte")
    Optional<String> fbPageId(@Param("id") UUID id, @Param("compte") UUID compte);

    @Query("SELECT r.typeCode FROM RattachementPage r WHERE r.utilisateurId = :compte AND r.fbPageId = :page")
    Optional<String> typeDeLaPage(@Param("compte") UUID compte, @Param("page") String fbPageId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM RattachementPage r WHERE r.id = :id AND r.utilisateurId = :compte")
    Optional<RattachementPage> verrouiller(@Param("id") UUID id, @Param("compte") UUID compte);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM RattachementPage r WHERE r.utilisateurId = :compte AND r.fbPageId = :page")
    Optional<RattachementPage> verrouillerPage(@Param("compte") UUID compte, @Param("page") String fbPageId);

    @Modifying
    @Query("UPDATE RattachementPage r SET r.dateDerniereUtilisation = :date WHERE r.id = :id AND r.utilisateurId = :compte")
    int noterUtilisation(@Param("id") UUID id, @Param("compte") UUID compte, @Param("date") OffsetDateTime date);

    /**
     * Les listes, les modèles et les traitements lisent encore toutes les lignes, sans distinguer les pages.
     * Ils ne sont donc ouverts qu'à la page reprise, et seulement si aucune autre page n'a de lignes.
     * À remplacer en phase 3 par un filtre sur le rattachement dans chaque requête.
     */
    @Query(value = """
            SELECT EXISTS (SELECT 1 FROM execution
                           WHERE rattachement_id = :id AND type_code = 'REPRISE' AND etat_code = 'TERMINE')
               AND NOT EXISTS (SELECT 1 FROM donnees_facebook_brutes WHERE rattachement_id <> :id)
               AND NOT EXISTS (SELECT 1 FROM donnees_facebook_encoded WHERE rattachement_id <> :id)
               AND NOT EXISTS (SELECT 1 FROM modeles_classification_facebook WHERE rattachement_id <> :id)
            """, nativeQuery = true)
    boolean detientLesDonnees(@Param("id") UUID id);

    @Query(value = """
            SELECT EXISTS (SELECT 1 FROM execution WHERE rattachement_id = :id)
                OR EXISTS (SELECT 1 FROM donnees_facebook_brutes WHERE rattachement_id = :id)
                OR EXISTS (SELECT 1 FROM donnees_facebook_encoded WHERE rattachement_id = :id)
                OR EXISTS (SELECT 1 FROM modeles_classification_facebook WHERE rattachement_id = :id)
            """, nativeQuery = true)
    boolean possedeUnHistorique(@Param("id") UUID id);
}
