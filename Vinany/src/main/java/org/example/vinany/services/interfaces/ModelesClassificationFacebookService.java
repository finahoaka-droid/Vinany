package org.example.vinany.services.interfaces;

import org.example.vinany.models.ModelesClassificationFacebook;
import org.example.vinany.models.dto.ModelesClassificationFacebookSearch;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.util.List;

public interface ModelesClassificationFacebookService {
    Page<ModelesClassificationFacebook> getAllModelesClassificationFacebook(Pageable pageable);

    Page<ModelesClassificationFacebook> getAllModelesClassificationFacebook(Pageable pageable, ModelesClassificationFacebookSearch object);

    ModelesClassificationFacebook getModelesClassificationFacebookById(Integer id);

    String exportModelesClassificationFacebookToCSV(List<ModelesClassificationFacebook> modelesClassificationFacebook);

    ModelesClassificationFacebook createModelesClassificationFacebook(ModelesClassificationFacebook modelesClassificationFacebook);

    ModelesClassificationFacebook updateModelesClassificationFacebook(Integer id, ModelesClassificationFacebook modelesClassificationFacebook);

    void deleteModelesClassificationFacebook(Integer id);
}

