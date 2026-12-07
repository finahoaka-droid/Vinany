package org.example.vinany.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.example.vinany.models.ModelesClassificationFacebook;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface ModelesClassificationFacebookRepository extends JpaRepository<ModelesClassificationFacebook, Integer>, JpaSpecificationExecutor<ModelesClassificationFacebook> {

}

