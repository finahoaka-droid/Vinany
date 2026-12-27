package org.example.vinany.services;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.example.vinany.models.ModelesClassificationFacebook;
import org.example.vinany.models.dto.ModelesClassificationFacebookSearch;
import org.springframework.stereotype.Service;
import org.example.vinany.repositories.ModelesClassificationFacebookRepository;
import java.util.Optional;
import org.example.vinany.services.interfaces.ModelesClassificationFacebookService;
import org.example.vinany.specification.ModelesClassificationFacebookSpecification;
import org.example.vinany.specification.PageSpecification;
import org.example.vinany.exception.ResourceNotFoundException;
import org.example.vinany.exception.InternalServerErrorException;
import org.example.vinany.utils.ExportUtils;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class DefaultModelesClassificationFacebookService implements ModelesClassificationFacebookService {
	private final ModelesClassificationFacebookRepository modelesClassificationFacebookRepository;

	public DefaultModelesClassificationFacebookService(ModelesClassificationFacebookRepository modelesClassificationFacebookRepository) {
	   this.modelesClassificationFacebookRepository = modelesClassificationFacebookRepository;
	}

	/** Relit les lignes en base : la liste reçue ne sert qu'à désigner les identifiants et leur ordre. */
	@Override
	public String exportModelesClassificationFacebookToCSV(UUID page, List<ModelesClassificationFacebook> modelesClassificationFacebook) {
	   List<Integer> ids = modelesClassificationFacebook.stream().map(ModelesClassificationFacebook::getId).filter(Objects::nonNull).toList();
	   Map<Integer, ModelesClassificationFacebook> lignes = modelesClassificationFacebookRepository.findByRattachementIdAndIdIn(page, ids).stream()
	           .collect(Collectors.toMap(ModelesClassificationFacebook::getId, Function.identity()));
	   return ExportUtils.generateCsv(ids.stream().distinct().map(lignes::get).filter(Objects::nonNull).toList());
	}

	@Override
	public Page<ModelesClassificationFacebook> getAllModelesClassificationFacebook(UUID page, Pageable pageable) {
	    try {
	        return modelesClassificationFacebookRepository.findAll(PageSpecification.dePage(page), pageable);
	    } catch (Exception ex) {
	        throw new InternalServerErrorException("Error while retrieving modeles classification facebook", ex);
	    }
	}

	@Override
	public Page<ModelesClassificationFacebook> getAllModelesClassificationFacebook(UUID page, Pageable pageable, ModelesClassificationFacebookSearch object) {
	    try {
	        Specification<ModelesClassificationFacebook> spec = PageSpecification.<ModelesClassificationFacebook>dePage(page).and(ModelesClassificationFacebookSpecification.filter(object));
	        return modelesClassificationFacebookRepository.findAll(spec, pageable);
	    } catch (Exception ex) {
	        throw new InternalServerErrorException("Error while retrieving modeles classification facebook", ex);
	    }
	}

	@Override
	public ModelesClassificationFacebook getModelesClassificationFacebookById(UUID page, Integer id) {
	    Optional<ModelesClassificationFacebook> modelesClassificationFacebook = modelesClassificationFacebookRepository.findByIdAndRattachementId(id, page);
	    if (modelesClassificationFacebook.isPresent()) {
	        return modelesClassificationFacebook.get();
	    } else {
	        throw new ResourceNotFoundException("ModelesClassificationFacebook not found with id : " + id);
	    }
	}

	@Override
	@Transactional
	public ModelesClassificationFacebook renommer(UUID page, Integer id, String nom) {
	    ModelesClassificationFacebook modele = getModelesClassificationFacebookById(page, id);
	    modele.setNomModele(nom);
	    return modele;
	}

	@Override
	public void deleteModelesClassificationFacebook(UUID page, Integer id) {
	    try {
	        modelesClassificationFacebookRepository.findByIdAndRattachementId(id, page).ifPresent(modelesClassificationFacebookRepository::delete);
	    } catch (Exception ex) {
	        throw new InternalServerErrorException("Error while deleting modeles classification facebook", ex);
	    }
	}
}

