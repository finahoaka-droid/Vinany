package org.example.vinany.services.interfaces;

import org.example.vinany.models.DonneesFacebookEncoded;
import org.example.vinany.models.dto.DonneesFacebookEncodedSearch;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;    
import java.util.List;
import java.util.UUID;


public interface DonneesFacebookEncodedService {
    Page<DonneesFacebookEncoded> getAllDonneesFacebookEncoded(UUID page, Pageable pageable);

    Page<DonneesFacebookEncoded> getAllDonneesFacebookEncoded(UUID page, Pageable pageable, DonneesFacebookEncodedSearch object);

    DonneesFacebookEncoded getDonneesFacebookEncodedById(UUID page, Integer id);

    public String exportDonneesFacebookEncodedToCSV(UUID page, List<DonneesFacebookEncoded> donneesFacebookEncoded);

    

    DonneesFacebookEncoded createDonneesFacebookEncoded(UUID page, DonneesFacebookEncoded donneesFacebookEncoded);

    DonneesFacebookEncoded updateDonneesFacebookEncoded(UUID page, Integer id, DonneesFacebookEncoded donneesFacebookEncoded);

    void deleteDonneesFacebookEncoded(UUID page, Integer id);
    

}
