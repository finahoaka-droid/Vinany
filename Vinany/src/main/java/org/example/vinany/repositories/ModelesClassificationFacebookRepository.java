package org.example.vinany.repositories;

import org.example.vinany.dto.VersionModele;
import org.example.vinany.models.ModelesClassificationFacebook;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Toute lecture demandée par un utilisateur porte la page. */
public interface ModelesClassificationFacebookRepository extends JpaRepository<ModelesClassificationFacebook, Integer>, JpaSpecificationExecutor<ModelesClassificationFacebook> {

    Optional<ModelesClassificationFacebook> findByIdAndRattachementId(Integer id, UUID rattachementId);

    List<ModelesClassificationFacebook> findByRattachementIdAndIdIn(UUID rattachementId, Collection<Integer> ids);

    long countByRattachementId(UUID rattachementId);

    /** Versions de la page sans leur binaire, la plus récente en premier. */
    @Query("SELECT new org.example.vinany.dto.VersionModele(m.id, m.executionId, m.variableCible, m.nomModele, "
            + "m.dateEntrainement, m.algorithmeCode, m.verdictCode, m.nbPublications, e.versionEncodeur, m.compatibiliteCode) "
            + "FROM ModelesClassificationFacebook m LEFT JOIN Execution e ON e.id = m.executionId "
            + "WHERE m.rattachementId = :page ORDER BY m.dateEntrainement DESC NULLS LAST, m.id DESC")
    List<VersionModele> versions(@Param("page") UUID page);

    /** Zéro ou un binaire. Une liste, car Spring Data recopie un Optional de tableau octet par octet (1,8 s pour 12 Mo). */
    @Query("SELECT m.modeleBinaire FROM ModelesClassificationFacebook m WHERE m.rattachementId = :page AND m.id = :id")
    List<byte[]> binaire(@Param("page") UUID page, @Param("id") Integer id);
}
