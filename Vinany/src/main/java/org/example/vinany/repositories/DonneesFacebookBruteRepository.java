package org.example.vinany.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.example.vinany.models.DonneesFacebookBrute;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

public interface DonneesFacebookBruteRepository extends JpaRepository<DonneesFacebookBrute, Integer>, JpaSpecificationExecutor<DonneesFacebookBrute> {

    java.util.List<DonneesFacebookBrute> findByFbPostIdIn(java.util.Collection<String> fbPostIds);

    @Query("select b.fbPostId, b.message from DonneesFacebookBrute b "
            + "where b.fbPostId is not null and b.message is not null")
    java.util.List<Object[]> findIdentifiantsEtTextes();

    /** Texte de chaque publication, par identifiant Facebook. Les textes non collectés sont absents. */
    default java.util.Map<String, String> textesParPublication() {
        java.util.Map<String, String> textes = new java.util.HashMap<>();
        for (Object[] ligne : findIdentifiantsEtTextes()) textes.put((String) ligne[0], (String) ligne[1]);
        return textes;
    }

}
