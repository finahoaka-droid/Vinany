package org.example.vinany.repositories;

import jakarta.persistence.LockModeType;
import org.example.vinany.models.Execution;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ExecutionRepository extends JpaRepository<Execution, UUID> {

    Optional<Execution> findFirstByRattachementIdAndTypeCodeOrderByDateCreationDesc(UUID rattachementId, String typeCode);

    Optional<Execution> findFirstByRattachementIdAndTypeCodeAndEtatCodeInOrderByDateCreationDesc(
            UUID rattachementId, String typeCode, Collection<String> etats);

    List<Execution> findTop20ByRattachementIdAndTypeCodeAndEtatCodeInOrderByDateCreationDesc(
            UUID rattachementId, String typeCode, Collection<String> etats);

    boolean existsByRattachementIdAndEtatCodeIn(UUID rattachementId, Collection<String> etats);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT e FROM Execution e WHERE e.id = :id")
    Optional<Execution> verrouiller(@Param("id") UUID id);

    @Modifying
    @Query("UPDATE Execution e SET e.etapeCode = :etape, e.progressionActuelle = :actuel, e.progressionTotale = :total, "
            + "e.dateBattement = :date WHERE e.id = :id AND e.etatCode = 'EN_COURS'")
    int avancer(@Param("id") UUID id, @Param("etape") String etape, @Param("actuel") Integer actuel,
                @Param("total") Integer total, @Param("date") OffsetDateTime date);

    @Modifying
    @Query("UPDATE Execution e SET e.dateBattement = :date WHERE e.id IN :ids AND e.etatCode IN ('EN_ATTENTE', 'EN_COURS')")
    int battre(@Param("ids") Collection<UUID> ids, @Param("date") OffsetDateTime date);

    /** Une tâche muette appartient à un serveur arrêté. */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE Execution e SET e.etatCode = 'ERREUR', e.dateFin = :date WHERE e.rattachementId = :page "
            + "AND e.etatCode IN ('EN_ATTENTE', 'EN_COURS') AND (e.dateBattement IS NULL OR e.dateBattement < :limite)")
    int abandonnerMuettes(@Param("page") UUID page, @Param("limite") OffsetDateTime limite, @Param("date") OffsetDateTime date);

    @Modifying
    @Query("UPDATE Execution e SET e.etatCode = 'ERREUR', e.dateFin = :date WHERE e.id IN :ids "
            + "AND e.etatCode IN ('EN_ATTENTE', 'EN_COURS')")
    int abandonner(@Param("ids") Collection<UUID> ids, @Param("date") OffsetDateTime date);
}
