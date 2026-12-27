package org.example.vinany.repositories;

import org.example.vinany.models.PreferenceColonnes;
import org.example.vinany.models.PreferenceColonnesId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.UUID;

public interface PreferenceColonnesRepository extends JpaRepository<PreferenceColonnes, PreferenceColonnesId> {

    @Modifying
    @Query("DELETE FROM PreferenceColonnes p WHERE p.id.utilisateurId = :utilisateurId")
    void supprimerDuCompte(@Param("utilisateurId") UUID utilisateurId);
}
