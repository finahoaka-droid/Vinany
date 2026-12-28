package org.example.vinany.repositories;

import org.example.vinany.models.PublicationSuivie;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PublicationSuivieRepository extends JpaRepository<PublicationSuivie, String> {

    /** Les identifiants Facebook commencent par celui de la page : {@code pageId_...}. */
    List<PublicationSuivie> findByFbPostIdStartingWithOrderByDatePublicationDesc(String prefixe);
}
