package org.example.vinany.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.example.vinany.models.DonneesFacebookEncoded;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface DonneesFacebookEncodedRepository extends JpaRepository<DonneesFacebookEncoded, Integer>, JpaSpecificationExecutor<DonneesFacebookEncoded> {

    java.util.List<DonneesFacebookEncoded> findByFbPostIdIn(java.util.Collection<String> fbPostIds);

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
