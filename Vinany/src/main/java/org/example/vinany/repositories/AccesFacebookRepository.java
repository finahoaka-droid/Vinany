package org.example.vinany.repositories;

import org.example.vinany.models.AccesFacebook;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;
import java.util.UUID;

public interface AccesFacebookRepository extends JpaRepository<AccesFacebook, UUID> {

    /** Le nonce identifie le jeton contrôlé : le résultat est ignoré si le jeton a changé entre-temps. */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE AccesFacebook a SET a.etatCode = :etat, a.codeErreur = :erreur, a.dateControle = :date "
            + "WHERE a.rattachementId = :id AND a.nonce = :nonce")
    int noterControle(@Param("id") UUID id, @Param("nonce") byte[] nonce, @Param("etat") String etat,
                      @Param("erreur") String erreur, @Param("date") OffsetDateTime date);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE AccesFacebook a SET a.jetonChiffre = :jeton, a.nonce = :nouveau, a.versionCle = :cle "
            + "WHERE a.rattachementId = :id AND a.nonce = :nonce")
    int rechiffrer(@Param("id") UUID id, @Param("nonce") byte[] nonce, @Param("jeton") byte[] jeton,
                   @Param("nouveau") byte[] nouveau, @Param("cle") String cle);

    /** Les droits relevés appartiennent au jeton : ils partent avec lui. */
    @Modifying
    @Query(value = "DELETE FROM acces_permission WHERE rattachement_id = :id", nativeQuery = true)
    void supprimerPermissions(@Param("id") UUID id);
}
