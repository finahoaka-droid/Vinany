package org.example.vinany.services;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;      
import org.springframework.data.jpa.domain.Specification;
import org.example.vinany.models.DonneesFacebookBrute;
import org.example.vinany.models.dto.DonneesFacebookBruteSearch;
import org.springframework.stereotype.Service;
import org.example.vinany.repositories.DonneesFacebookBruteRepository;
import org.example.vinany.repositories.DonneesFacebookEncodedRepository;
import org.springframework.transaction.annotation.Transactional;
import java.util.Optional;
import org.example.vinany.services.interfaces.DonneesFacebookBruteService;
import org.example.vinany.specification.DonneesFacebookBruteSpecification;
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
public class DefaultDonneesFacebookBruteService implements DonneesFacebookBruteService {
	private final DonneesFacebookBruteRepository donneesFacebookBruteRepository;
	private final DonneesFacebookEncodedRepository donneesFacebookEncodedRepository;

	public DefaultDonneesFacebookBruteService(DonneesFacebookBruteRepository donneesFacebookBruteRepository,
	                                          DonneesFacebookEncodedRepository donneesFacebookEncodedRepository) {
	   this.donneesFacebookEncodedRepository = donneesFacebookEncodedRepository;
	   this.donneesFacebookBruteRepository = donneesFacebookBruteRepository;
	}

	/** Relit les lignes en base : la liste reçue ne sert qu'à désigner les identifiants et leur ordre. */
	@Override
	public String exportDonneesFacebookBruteToCSV(UUID page, List<DonneesFacebookBrute> donneesFacebookBrute) {
	   List<Integer> ids = donneesFacebookBrute.stream().map(DonneesFacebookBrute::getId).filter(Objects::nonNull).toList();
	   Map<Integer, DonneesFacebookBrute> lignes = donneesFacebookBruteRepository.findByRattachementIdAndIdIn(page, ids).stream()
	           .collect(Collectors.toMap(DonneesFacebookBrute::getId, Function.identity()));
	   return ExportUtils.generateCsv(ids.stream().distinct().map(lignes::get).filter(Objects::nonNull).toList());
	}  

	@Override
	public Page<DonneesFacebookBrute> getAllDonneesFacebookBrute(UUID page, Pageable pageable) {
	    try {
	        return donneesFacebookBruteRepository.findAll(PageSpecification.dePage(page), pageable);
	    } catch (Exception ex) {
	        throw new InternalServerErrorException("Error while retrieving donnees facebook brute", ex);
	    }
	}

	@Override
	public Page<DonneesFacebookBrute> getAllDonneesFacebookBrute(UUID page, Pageable pageable, DonneesFacebookBruteSearch object) {
	    try {
	        Specification<DonneesFacebookBrute> spec=PageSpecification.<DonneesFacebookBrute>dePage(page).and(DonneesFacebookBruteSpecification.filter(object));
	        return donneesFacebookBruteRepository.findAll(spec, pageable);
	    } catch (Exception ex) {
	        throw new InternalServerErrorException("Error while retrieving donnees facebook brute", ex);
	    }
	}

	@Override
	public DonneesFacebookBrute getDonneesFacebookBruteById(UUID page, Integer id) {
	    Optional<DonneesFacebookBrute> donneesFacebookBrute = donneesFacebookBruteRepository.findByIdAndRattachementId(id, page);
	    if (donneesFacebookBrute.isPresent()) {
	        return donneesFacebookBrute.get();
	    } else {
	        throw new ResourceNotFoundException("DonneesFacebookBrute not found with id : " + id);
	    }
	}

	@Override
	public DonneesFacebookBrute createDonneesFacebookBrute(UUID page, DonneesFacebookBrute donneesFacebookBrute) {
	    try {
	        donneesFacebookBrute.setId(null);
	        donneesFacebookBrute.setRattachementId(page);
	        return donneesFacebookBruteRepository.save(donneesFacebookBrute);
	    } catch (DataIntegrityViolationException ex) {
	        throw ex;
	    } catch (Exception ex) {
	        throw new InternalServerErrorException("Error while creating donnees facebook brute", ex);
	    }
	}

	@Override
	public DonneesFacebookBrute updateDonneesFacebookBrute(UUID page, Integer id, DonneesFacebookBrute donneesFacebookBrute) {
	    Optional<DonneesFacebookBrute> existingDonneesFacebookBrute = donneesFacebookBruteRepository.findByIdAndRattachementId(id, page);
	    if (existingDonneesFacebookBrute.isPresent()) {
	        donneesFacebookBrute.setId(id);
	        donneesFacebookBrute.setRattachementId(page);
	        donneesFacebookBrute.setDerniereCollecteId(existingDonneesFacebookBrute.get().getDerniereCollecteId());
	        try {
	            return donneesFacebookBruteRepository.save(donneesFacebookBrute);
	    } catch (DataIntegrityViolationException ex) {
	            throw ex;    
	    } catch (Exception ex) {
	            throw new InternalServerErrorException("Error while updating donnees facebook brute", ex);
	        }
	    } else {
	        throw new ResourceNotFoundException("DonneesFacebookBrute not found with id : " + id);
	    }
	}

	/** La ligne encodée de la même publication part avec elle. */
	@Override
	@Transactional
	public void deleteDonneesFacebookBrute(UUID page, Integer id) {
	    try {
	        donneesFacebookBruteRepository.findByIdAndRattachementId(id, page).ifPresent(ligne -> {
	            if (ligne.getFbPostId() != null) {
	                donneesFacebookEncodedRepository.deleteByRattachementIdAndFbPostId(page, ligne.getFbPostId());
	            }
	            donneesFacebookBruteRepository.delete(ligne);
	        });
	    } catch (Exception ex) {
	        throw new InternalServerErrorException("Error while deleting donnees facebook brute", ex);
	    }
	}



}
