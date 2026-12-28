package org.example.vinany.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.example.vinany.models.ModelesClassificationFacebook;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface ModelesClassificationFacebookRepository extends JpaRepository<ModelesClassificationFacebook, Integer>, JpaSpecificationExecutor<ModelesClassificationFacebook> {

    /** Cible, moment et identifiant du dernier modèle de chaque couple, sans charger les modèles. */
    @org.springframework.data.jpa.repository.Query("select m.variableCible, m.momentHeures, max(m.id) "
            + "from ModelesClassificationFacebook m group by m.variableCible, m.momentHeures")
    java.util.List<Object[]> findDerniersParMoment();
}
