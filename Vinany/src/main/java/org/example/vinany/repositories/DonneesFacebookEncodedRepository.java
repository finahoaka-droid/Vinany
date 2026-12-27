package org.example.vinany.repositories;

import org.example.vinany.models.DonneesFacebookEncoded;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Toute lecture demandée par un utilisateur porte la page. */
public interface DonneesFacebookEncodedRepository extends JpaRepository<DonneesFacebookEncoded, Integer>, JpaSpecificationExecutor<DonneesFacebookEncoded> {

    Optional<DonneesFacebookEncoded> findByIdAndRattachementId(Integer id, UUID rattachementId);

    List<DonneesFacebookEncoded> findByRattachementIdAndIdIn(UUID rattachementId, Collection<Integer> ids);

    List<DonneesFacebookEncoded> findByRattachementIdAndFbPostIdIn(UUID rattachementId, Collection<String> fbPostIds);

    void deleteByRattachementIdAndFbPostId(UUID rattachementId, String fbPostId);

    /** Publications de la page, de la plus ancienne à la plus récente. Une ligne sans date passe en premier. */
    @Query("SELECT e FROM DonneesFacebookEncoded e WHERE e.rattachementId = :page ORDER BY e.datePublication NULLS FIRST, e.id")
    List<DonneesFacebookEncoded> chronologie(@Param("page") UUID page);
}
