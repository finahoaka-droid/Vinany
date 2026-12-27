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
import org.example.vinany.exception.ResourceNotFoundException;
import org.example.vinany.exception.InternalServerErrorException;
import org.example.vinany.utils.ExportUtils;
import org.springframework.dao.DataIntegrityViolationException;
import java.util.List;


@Service
public class DefaultDonneesFacebookEncodedService implements DonneesFacebookEncodedService {
	private final DonneesFacebookEncodedRepository donneesFacebookEncodedRepository;

	public DefaultDonneesFacebookEncodedService(DonneesFacebookEncodedRepository donneesFacebookEncodedRepository) {
	   this.donneesFacebookEncodedRepository = donneesFacebookEncodedRepository;
	}

	@Override
	public String exportDonneesFacebookEncodedToCSV(List<DonneesFacebookEncoded> donneesFacebookEncoded) {
	   return ExportUtils.generateCsv(donneesFacebookEncoded);
	}  

	@Override
	public Page<DonneesFacebookEncoded> getAllDonneesFacebookEncoded(Pageable pageable) {
	    try {
	        return donneesFacebookEncodedRepository.findAll(pageable);
	    } catch (Exception ex) {
	        throw new InternalServerErrorException("Error while retrieving donnees facebook encoded", ex);
	    }
	}

	@Override
	public Page<DonneesFacebookEncoded> getAllDonneesFacebookEncoded(Pageable pageable, DonneesFacebookEncodedSearch object) {
	    try {
	        Specification<DonneesFacebookEncoded> spec=DonneesFacebookEncodedSpecification.filter(object);
	        return donneesFacebookEncodedRepository.findAll(spec, pageable);
	    } catch (Exception ex) {
	        throw new InternalServerErrorException("Error while retrieving donnees facebook encoded", ex);
	    }
	}

	@Override
	public DonneesFacebookEncoded getDonneesFacebookEncodedById(Integer id) {
	    Optional<DonneesFacebookEncoded> donneesFacebookEncoded = donneesFacebookEncodedRepository.findById(id);
	    if (donneesFacebookEncoded.isPresent()) {
	        return donneesFacebookEncoded.get();
	    } else {
	        throw new ResourceNotFoundException("DonneesFacebookEncoded not found with id : " + id);
	    }
	}

	@Override
	public DonneesFacebookEncoded createDonneesFacebookEncoded(DonneesFacebookEncoded donneesFacebookEncoded) {
	    try {
	        return donneesFacebookEncodedRepository.save(donneesFacebookEncoded);
	    } catch (DataIntegrityViolationException ex) {
	        throw ex;
	    } catch (Exception ex) {
	        throw new InternalServerErrorException("Error while creating donnees facebook encoded", ex);
	    }
	}

	@Override
	public DonneesFacebookEncoded updateDonneesFacebookEncoded(Integer id, DonneesFacebookEncoded donneesFacebookEncoded) {
	    Optional<DonneesFacebookEncoded> existingDonneesFacebookEncoded = donneesFacebookEncodedRepository.findById(id);
	    if (existingDonneesFacebookEncoded.isPresent()) {
	        donneesFacebookEncoded.setId(id);
	        conserverChampsCollectes(existingDonneesFacebookEncoded.get(), donneesFacebookEncoded);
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

	/** Le formulaire n'affiche pas ces champs, venus de la collecte : une valeur absente garde celle en base. */
	private static void conserverChampsCollectes(DonneesFacebookEncoded enBase, DonneesFacebookEncoded modifie) {
	    if (modifie.getFbPostId() == null) modifie.setFbPostId(enBase.getFbPostId());
	    if (modifie.getDatePublication() == null) modifie.setDatePublication(enBase.getDatePublication());
	    if (modifie.getReel() == null) modifie.setReel(enBase.getReel());
	    if (modifie.getSansTexte() == null) modifie.setSansTexte(enBase.getSansTexte());
	    if (modifie.getNbEmojis() == null) modifie.setNbEmojis(enBase.getNbEmojis());
	    if (modifie.getNbSautsLigne() == null) modifie.setNbSautsLigne(enBase.getNbSautsLigne());
	    if (modifie.getNbExclamations() == null) modifie.setNbExclamations(enBase.getNbExclamations());
	    if (modifie.getPartMajuscules() == null) modifie.setPartMajuscules(enBase.getPartMajuscules());
	    if (modifie.getNbChiffres() == null) modifie.setNbChiffres(enBase.getNbChiffres());
	    if (modifie.getSponsorisee() == null) modifie.setSponsorisee(enBase.getSponsorisee());
	}

	@Override
	public void deleteDonneesFacebookEncoded(Integer id) {
	    try {
	        donneesFacebookEncodedRepository.deleteById(id);
	    } catch (Exception ex) {
	        throw new InternalServerErrorException("Error while deleting donnees facebook encoded", ex);
	    }
	}



}
