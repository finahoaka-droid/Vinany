package org.example.vinany.services.interfaces;

import org.example.vinany.models.ModelesClassificationFacebook;
import org.example.vinany.models.dto.ModelesClassificationFacebookSearch;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.util.List;
import java.util.UUID;

public interface ModelesClassificationFacebookService {
    Page<ModelesClassificationFacebook> getAllModelesClassificationFacebook(UUID page, Pageable pageable);

    Page<ModelesClassificationFacebook> getAllModelesClassificationFacebook(UUID page, Pageable pageable, ModelesClassificationFacebookSearch object);

    ModelesClassificationFacebook getModelesClassificationFacebookById(UUID page, Integer id);

    String exportModelesClassificationFacebookToCSV(UUID page, List<ModelesClassificationFacebook> modelesClassificationFacebook);

    /** Seul le nom se modifie : les autres valeurs viennent de l'entraînement. */
    ModelesClassificationFacebook renommer(UUID page, Integer id, String nom);

    void deleteModelesClassificationFacebook(UUID page, Integer id);
}

