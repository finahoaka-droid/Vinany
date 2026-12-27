package org.example.vinany.repositories;

import org.example.vinany.models.DonneesFacebookBrute;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Toute lecture demandée par un utilisateur porte la page. */
public interface DonneesFacebookBruteRepository extends JpaRepository<DonneesFacebookBrute, Integer>, JpaSpecificationExecutor<DonneesFacebookBrute> {

    Optional<DonneesFacebookBrute> findByIdAndRattachementId(Integer id, UUID rattachementId);

    List<DonneesFacebookBrute> findByRattachementIdAndIdIn(UUID rattachementId, Collection<Integer> ids);

    List<DonneesFacebookBrute> findByRattachementIdAndFbPostIdIn(UUID rattachementId, Collection<String> fbPostIds);

    List<DonneesFacebookBrute> findByRattachementIdOrderById(UUID rattachementId);

    long countByRattachementId(UUID rattachementId);

    @Query("SELECT max(b.datePublication) FROM DonneesFacebookBrute b WHERE b.rattachementId = :page AND b.datePublication < :date")
    LocalDateTime dernierePublicationAvant(@Param("page") UUID page, @Param("date") LocalDateTime date);
}
