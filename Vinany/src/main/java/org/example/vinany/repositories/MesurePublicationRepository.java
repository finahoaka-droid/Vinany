package org.example.vinany.repositories;

import org.example.vinany.models.MesurePublication;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface MesurePublicationRepository extends JpaRepository<MesurePublication, Integer> {

    List<MesurePublication> findByFbPostIdIn(Collection<String> fbPostIds);
}
