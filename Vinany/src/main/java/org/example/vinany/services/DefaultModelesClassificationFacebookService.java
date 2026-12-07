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
import org.example.vinany.exception.ResourceNotFoundException;
import org.example.vinany.exception.InternalServerErrorException;
import org.example.vinany.utils.ExportUtils;
import org.springframework.dao.DataIntegrityViolationException;
import java.util.List;

@Service
public class DefaultModelesClassificationFacebookService implements ModelesClassificationFacebookService {
	private final ModelesClassificationFacebookRepository modelesClassificationFacebookRepository;

	public DefaultModelesClassificationFacebookService(ModelesClassificationFacebookRepository modelesClassificationFacebookRepository) {
	   this.modelesClassificationFacebookRepository = modelesClassificationFacebookRepository;
	}

	@Override
	public String exportModelesClassificationFacebookToCSV(List<ModelesClassificationFacebook> modelesClassificationFacebook) {
	   return ExportUtils.generateCsv(modelesClassificationFacebook);
	}

	@Override
	public Page<ModelesClassificationFacebook> getAllModelesClassificationFacebook(Pageable pageable) {
	    try {
	        return modelesClassificationFacebookRepository.findAll(pageable);
	    } catch (Exception ex) {
	        throw new InternalServerErrorException("Error while retrieving modeles classification facebook", ex);
	    }
	}

	@Override
	public Page<ModelesClassificationFacebook> getAllModelesClassificationFacebook(Pageable pageable, ModelesClassificationFacebookSearch object) {
	    try {
	        Specification<ModelesClassificationFacebook> spec = ModelesClassificationFacebookSpecification.filter(object);
	        return modelesClassificationFacebookRepository.findAll(spec, pageable);
	    } catch (Exception ex) {
	        throw new InternalServerErrorException("Error while retrieving modeles classification facebook", ex);
	    }
	}

	@Override
	public ModelesClassificationFacebook getModelesClassificationFacebookById(Integer id) {
	    Optional<ModelesClassificationFacebook> modelesClassificationFacebook = modelesClassificationFacebookRepository.findById(id);
	    if (modelesClassificationFacebook.isPresent()) {
	        return modelesClassificationFacebook.get();
	    } else {
	        throw new ResourceNotFoundException("ModelesClassificationFacebook not found with id : " + id);
	    }
	}

	@Override
	public ModelesClassificationFacebook createModelesClassificationFacebook(ModelesClassificationFacebook modelesClassificationFacebook) {
	    try {
	        return modelesClassificationFacebookRepository.save(modelesClassificationFacebook);
	    } catch (DataIntegrityViolationException ex) {
	        throw ex;
	    } catch (Exception ex) {
	        throw new InternalServerErrorException("Error while creating modeles classification facebook", ex);
	    }
	}

	@Override
	public ModelesClassificationFacebook updateModelesClassificationFacebook(Integer id, ModelesClassificationFacebook modelesClassificationFacebook) {
	    Optional<ModelesClassificationFacebook> existingModelesClassificationFacebook = modelesClassificationFacebookRepository.findById(id);
	    if (existingModelesClassificationFacebook.isPresent()) {
	        modelesClassificationFacebook.setId(id);
	        try {
	            return modelesClassificationFacebookRepository.save(modelesClassificationFacebook);
	        } catch (DataIntegrityViolationException ex) {
	            throw ex;
	        } catch (Exception ex) {
	            throw new InternalServerErrorException("Error while updating modeles classification facebook", ex);
	        }
	    } else {
	        throw new ResourceNotFoundException("ModelesClassificationFacebook not found with id : " + id);
	    }
	}

	@Override
	public void deleteModelesClassificationFacebook(Integer id) {
	    try {
	        modelesClassificationFacebookRepository.deleteById(id);
	    } catch (Exception ex) {
	        throw new InternalServerErrorException("Error while deleting modeles classification facebook", ex);
	    }
	}
}

