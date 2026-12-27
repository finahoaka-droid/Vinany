package org.example.vinany.repositories;

import org.example.vinany.models.ModelesClassificationFacebook;
import org.springframework.data.domain.Limit;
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

    /** Modèles sérialisés de la page pour une cible, le plus récent en premier. */
    @Query("SELECT m.modeleBinaire FROM ModelesClassificationFacebook m WHERE m.rattachementId = :page "
            + "AND m.variableCible = :cible ORDER BY m.dateEntrainement DESC NULLS LAST, m.id DESC")
    List<byte[]> binaires(@Param("page") UUID page, @Param("cible") String cible, Limit limite);
}
