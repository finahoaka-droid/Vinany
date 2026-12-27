package org.example.vinany.services.interfaces;

import org.example.vinany.models.DonneesFacebookBrute;
import org.example.vinany.models.dto.DonneesFacebookBruteSearch;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;    
import java.util.List;
import java.util.UUID;


public interface DonneesFacebookBruteService {
    Page<DonneesFacebookBrute> getAllDonneesFacebookBrute(UUID page, Pageable pageable);

    Page<DonneesFacebookBrute> getAllDonneesFacebookBrute(UUID page, Pageable pageable, DonneesFacebookBruteSearch object);

    DonneesFacebookBrute getDonneesFacebookBruteById(UUID page, Integer id);

    public String exportDonneesFacebookBruteToCSV(UUID page, List<DonneesFacebookBrute> donneesFacebookBrute);

    

    DonneesFacebookBrute createDonneesFacebookBrute(UUID page, DonneesFacebookBrute donneesFacebookBrute);

    DonneesFacebookBrute updateDonneesFacebookBrute(UUID page, Integer id, DonneesFacebookBrute donneesFacebookBrute);

    void deleteDonneesFacebookBrute(UUID page, Integer id);
    

}
