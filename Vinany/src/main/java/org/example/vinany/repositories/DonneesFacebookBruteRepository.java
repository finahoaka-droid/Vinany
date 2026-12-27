package org.example.vinany.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.example.vinany.models.DonneesFacebookBrute;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.UUID;

public interface DonneesFacebookBruteRepository extends JpaRepository<DonneesFacebookBrute, Integer>, JpaSpecificationExecutor<DonneesFacebookBrute> {

    java.util.List<DonneesFacebookBrute> findByFbPostIdIn(java.util.Collection<String> fbPostIds);

    /** Attribue à la page les lignes qui viennent d'être créées. Une ligne déjà attribuée ne change pas de page. */
    @Transactional
    @Modifying(flushAutomatically = true)
    @Query(value = "UPDATE donnees_facebook_brutes SET rattachement_id = :rattachement "
            + "WHERE rattachement_id IS NULL AND fb_post_id IN (:publications)", nativeQuery = true)
    int rattacher(@Param("rattachement") UUID rattachement, @Param("publications") Collection<String> publications);

}
