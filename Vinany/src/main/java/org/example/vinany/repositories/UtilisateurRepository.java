package org.example.vinany.repositories;

import jakarta.persistence.LockModeType;
import org.example.vinany.models.Utilisateur;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;

public interface UtilisateurRepository extends JpaRepository<Utilisateur, UUID> {

    Optional<Utilisateur> findByIdentifiant(String identifiant);

    boolean existsByIdentifiant(String identifiant);

    /** Verrouille la ligne : deux changements de mot de passe simultanés ne s'écrasent pas. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT u FROM Utilisateur u WHERE u.id = :id")
    Optional<Utilisateur> verrouiller(@Param("id") UUID id);

    /** N'écrit que la date, pour ne pas écraser un mot de passe réinitialisé au même moment. */
    @Modifying
    @Query("UPDATE Utilisateur u SET u.dateDerniereConnexion = :date WHERE u.id = :id")
    void noterConnexion(@Param("id") UUID id, @Param("date") OffsetDateTime date);

    @Query(value = "SELECT EXISTS (SELECT 1 FROM rattachement_page WHERE utilisateur_id = :id)", nativeQuery = true)
    boolean possedeUnePage(@Param("id") UUID id);
}
