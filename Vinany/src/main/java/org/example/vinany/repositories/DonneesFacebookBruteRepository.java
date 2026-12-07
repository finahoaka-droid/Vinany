package org.example.vinany.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.example.vinany.models.DonneesFacebookBrute;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface DonneesFacebookBruteRepository extends JpaRepository<DonneesFacebookBrute, Integer>, JpaSpecificationExecutor<DonneesFacebookBrute> {

    java.util.List<DonneesFacebookBrute> findByFbPostIdIn(java.util.Collection<String> fbPostIds);

}
