package org.example.vinany.repositories;

import org.example.vinany.models.AccesFacebook;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface AccesFacebookRepository extends JpaRepository<AccesFacebook, UUID> {

    /** Le nonce identifie le jeton contrôlé : le résultat est ignoré si le jeton a changé entre-temps. */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE AccesFacebook a SET a.etatCode = :etat, a.codeErreur = :erreur, a.dateControle = :date "
            + "WHERE a.rattachementId = :id AND a.nonce = :nonce")
    int noterControle(@Param("id") UUID id, @Param("nonce") byte[] nonce, @Param("etat") String etat,
                      @Param("erreur") String erreur, @Param("date") OffsetDateTime date);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE AccesFacebook a SET a.applicationMeta = :application, a.dateEmission = :emission, "
            + "a.dateExpiration = :expiration, a.dateFinDonnees = :finDonnees WHERE a.rattachementId = :id")
    void noterDiagnostic(@Param("id") UUID id, @Param("application") String application,
                         @Param("emission") OffsetDateTime emission, @Param("expiration") OffsetDateTime expiration,
                         @Param("finDonnees") OffsetDateTime finDonnees);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE AccesFacebook a SET a.jetonChiffre = :jeton, a.nonce = :nouveau, a.versionCle = :cle "
            + "WHERE a.rattachementId = :id AND a.nonce = :nonce")
    int rechiffrer(@Param("id") UUID id, @Param("nonce") byte[] nonce, @Param("jeton") byte[] jeton,
                   @Param("nouveau") byte[] nouveau, @Param("cle") String cle);

    /** Les droits relevés appartiennent au jeton : ils partent avec lui. */
    @Modifying
    @Query(value = "DELETE FROM acces_permission WHERE rattachement_id = :id", nativeQuery = true)
    void supprimerPermissions(@Param("id") UUID id);

    /** Une permission absente de la table de référence n'intéresse pas Vinany. */
    @Modifying
    @Query(value = "INSERT INTO acces_permission (rattachement_id, permission_code) "
            + "SELECT :id, code FROM permission_meta WHERE code IN (:codes)", nativeQuery = true)
    void ajouterPermissions(@Param("id") UUID id, @Param("codes") Collection<String> codes);

    @Query(value = "SELECT permission_code FROM acces_permission WHERE rattachement_id = :id", nativeQuery = true)
    List<String> permissions(@Param("id") UUID id);
}
