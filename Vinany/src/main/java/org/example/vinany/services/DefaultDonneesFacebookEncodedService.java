package org.example.vinany.services;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;      
import org.springframework.data.jpa.domain.Specification;
import org.example.vinany.models.DonneesFacebookEncoded;
import org.example.vinany.models.dto.DonneesFacebookEncodedSearch;
import org.springframework.stereotype.Service;
import org.example.vinany.repositories.DonneesFacebookEncodedRepository;
import java.util.Optional;
import org.example.vinany.services.interfaces.DonneesFacebookEncodedService;
import org.example.vinany.specification.DonneesFacebookEncodedSpecification;
import org.example.vinany.specification.PageSpecification;
import org.example.vinany.exception.ResourceNotFoundException;
import org.example.vinany.exception.InternalServerErrorException;
import org.example.vinany.utils.ExportUtils;
import org.springframework.dao.DataIntegrityViolationException;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;


@Service
public class DefaultDonneesFacebookEncodedService implements DonneesFacebookEncodedService {
	private final DonneesFacebookEncodedRepository donneesFacebookEncodedRepository;

	public DefaultDonneesFacebookEncodedService(DonneesFacebookEncodedRepository donneesFacebookEncodedRepository) {
	   this.donneesFacebookEncodedRepository = donneesFacebookEncodedRepository;
	}

	/** Relit les lignes en base : la liste reçue ne sert qu'à désigner les identifiants et leur ordre. */
	@Override
	public String exportDonneesFacebookEncodedToCSV(UUID page, List<DonneesFacebookEncoded> donneesFacebookEncoded) {
	   List<Integer> ids = donneesFacebookEncoded.stream().map(DonneesFacebookEncoded::getId).filter(Objects::nonNull).toList();
	   Map<Integer, DonneesFacebookEncoded> lignes = donneesFacebookEncodedRepository.findByRattachementIdAndIdIn(page, ids).stream()
	           .collect(Collectors.toMap(DonneesFacebookEncoded::getId, Function.identity()));
	   return ExportUtils.generateCsv(ids.stream().distinct().map(lignes::get).filter(Objects::nonNull).toList());
	}  

	@Override
	public Page<DonneesFacebookEncoded> getAllDonneesFacebookEncoded(UUID page, Pageable pageable) {
	    try {
	        return donneesFacebookEncodedRepository.findAll(PageSpecification.dePage(page), pageable);
	    } catch (Exception ex) {
	        throw new InternalServerErrorException("Error while retrieving donnees facebook encoded", ex);
	    }
	}

	@Override
	public Page<DonneesFacebookEncoded> getAllDonneesFacebookEncoded(UUID page, Pageable pageable, DonneesFacebookEncodedSearch object) {
	    try {
	        Specification<DonneesFacebookEncoded> spec=PageSpecification.<DonneesFacebookEncoded>dePage(page).and(DonneesFacebookEncodedSpecification.filter(object));
	        return donneesFacebookEncodedRepository.findAll(spec, pageable);
	    } catch (Exception ex) {
	        throw new InternalServerErrorException("Error while retrieving donnees facebook encoded", ex);
	    }
	}

	@Override
	public DonneesFacebookEncoded getDonneesFacebookEncodedById(UUID page, Integer id) {
	    Optional<DonneesFacebookEncoded> donneesFacebookEncoded = donneesFacebookEncodedRepository.findByIdAndRattachementId(id, page);
	    if (donneesFacebookEncoded.isPresent()) {
	        return donneesFacebookEncoded.get();
	    } else {
	        throw new ResourceNotFoundException("DonneesFacebookEncoded not found with id : " + id);
	    }
	}

	@Override
	public DonneesFacebookEncoded createDonneesFacebookEncoded(UUID page, DonneesFacebookEncoded donneesFacebookEncoded) {
	    try {
	        donneesFacebookEncoded.setId(null);
	        donneesFacebookEncoded.setRattachementId(page);
	        return donneesFacebookEncodedRepository.save(donneesFacebookEncoded);
	    } catch (DataIntegrityViolationException ex) {
	        throw ex;
	    } catch (Exception ex) {
	        throw new InternalServerErrorException("Error while creating donnees facebook encoded", ex);
	    }
	}

	@Override
	public DonneesFacebookEncoded updateDonneesFacebookEncoded(UUID page, Integer id, DonneesFacebookEncoded donneesFacebookEncoded) {
	    Optional<DonneesFacebookEncoded> existingDonneesFacebookEncoded = donneesFacebookEncodedRepository.findByIdAndRattachementId(id, page);
	    if (existingDonneesFacebookEncoded.isPresent()) {
	        donneesFacebookEncoded.setId(id);
	        donneesFacebookEncoded.setRattachementId(page);
	        try {
	            return donneesFacebookEncodedRepository.save(donneesFacebookEncoded);
	    } catch (DataIntegrityViolationException ex) {
	            throw ex;    
	    } catch (Exception ex) {
	            throw new InternalServerErrorException("Error while updating donnees facebook encoded", ex);
	        }
	    } else {
	        throw new ResourceNotFoundException("DonneesFacebookEncoded not found with id : " + id);
	    }
	}

	@Override
	public void deleteDonneesFacebookEncoded(UUID page, Integer id) {
	    try {
	        donneesFacebookEncodedRepository.findByIdAndRattachementId(id, page).ifPresent(donneesFacebookEncodedRepository::delete);
	    } catch (Exception ex) {
	        throw new InternalServerErrorException("Error while deleting donnees facebook encoded", ex);
	    }
	}



}
