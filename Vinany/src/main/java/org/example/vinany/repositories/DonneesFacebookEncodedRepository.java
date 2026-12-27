package org.example.vinany.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.example.vinany.models.DonneesFacebookEncoded;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.UUID;

public interface DonneesFacebookEncodedRepository extends JpaRepository<DonneesFacebookEncoded, Integer>, JpaSpecificationExecutor<DonneesFacebookEncoded> {

    java.util.List<DonneesFacebookEncoded> findByFbPostIdIn(java.util.Collection<String> fbPostIds);

    /** Attribue à la page les lignes qui viennent d'être créées. Une ligne déjà attribuée ne change pas de page. */
    @Transactional
    @Modifying(flushAutomatically = true)
    @Query(value = "UPDATE donnees_facebook_encoded SET rattachement_id = :rattachement "
            + "WHERE rattachement_id IS NULL AND fb_post_id IN (:publications)", nativeQuery = true)
    int rattacher(@Param("rattachement") UUID rattachement, @Param("publications") Collection<String> publications);

    /**
     * Toutes les lignes, de la plus ancienne à la plus récente. Les anciennes lignes sans date
     * de publication passent en premier (elles datent d'avant la migration), puis l'id départage.
     */
    default java.util.List<DonneesFacebookEncoded> findAllChronologique() {
        return findAll(org.springframework.data.domain.Sort.by(
                org.springframework.data.domain.Sort.Order.asc("datePublication").nullsFirst(),
                org.springframework.data.domain.Sort.Order.asc("id")));
    }

}
