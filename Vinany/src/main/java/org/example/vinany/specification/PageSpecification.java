package org.example.vinany.specification;

import org.springframework.data.jpa.domain.Specification;

import java.util.UUID;

/** Limite une recherche aux lignes d'une page rattachée. */
public final class PageSpecification {

    private PageSpecification() {
    }

    public static <T> Specification<T> dePage(UUID page) {
        return (ligne, requete, cb) -> cb.equal(ligne.get("rattachementId"), page);
    }
}
