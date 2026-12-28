package org.example.vinany.repositories;

import org.example.vinany.models.EstimationPublication;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EstimationPublicationRepository extends JpaRepository<EstimationPublication, Integer> {

    List<EstimationPublication> findByFbPostIdStartingWith(String prefixe);
}
