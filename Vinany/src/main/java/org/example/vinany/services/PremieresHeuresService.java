package org.example.vinany.services;

import org.example.vinany.models.MesurePublication;
import org.example.vinany.repositories.MesurePublicationRepository;
import org.example.vinany.services.FacebookGraphApiService.PremiersCommentaires;
import org.example.vinany.weka.PremieresHeures;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Mesures des publications à 3 h et 24 h. */
@Service
public class PremieresHeuresService {

    private final MesurePublicationRepository repository;

    public PremieresHeuresService(MesurePublicationRepository repository) {
        this.repository = repository;
    }

    /** Commentaires reçus à chaque âge connu, par identifiant Facebook. */
    public Map<String, Map<Integer, Integer>> commentairesParPublication() {
        Map<String, Map<Integer, Integer>> commentaires = new HashMap<>();
        for (MesurePublication m : repository.findAll()) {
            if (m.getCommentaires() == null) continue;
            commentaires.computeIfAbsent(m.getFbPostId(), k -> new HashMap<>())
                    .put(m.getAgeHeures(), m.getCommentaires());
        }
        return commentaires;
    }

    /**
     * Enregistre les commentaires reçus à chaque âge déjà atteint. Une mesure connue n'est jamais remplacée :
     * les commentaires supprimés depuis la fausseraient.
     *
     * @return nombre de mesures ajoutées
     */
    public int enregistrer(Collection<PremiersCommentaires> publications, LocalDateTime maintenant) {
        Map<String, MesurePublication> connues = new HashMap<>();
        for (MesurePublication m : repository.findByFbPostIdIn(
                publications.stream().map(PremiersCommentaires::fbPostId).toList())) {
            connues.put(m.getFbPostId() + "|" + m.getAgeHeures(), m);
        }
        List<MesurePublication> nouvelles = new ArrayList<>();
        for (PremiersCommentaires p : publications) {
            for (int age : PremieresHeures.MOMENTS) {
                if (p.publication().plusHours(age).isAfter(maintenant)) continue;
                if (connues.containsKey(p.fbPostId() + "|" + age)) continue;
                MesurePublication m = new MesurePublication();
                m.setFbPostId(p.fbPostId());
                m.setAgeHeures(age);
                m.setCommentaires(p.avant(age));
                m.setDateMesure(maintenant);
                nouvelles.add(m);
            }
        }
        repository.saveAll(nouvelles);
        return nouvelles.size();
    }

    public List<MesurePublication> lire(Collection<String> fbPostIds) {
        return repository.findByFbPostIdIn(fbPostIds);
    }

    public void completer(MesurePublication mesure, Double reactions, Double vues) {
        mesure.setReactions(reactions);
        mesure.setVues(vues);
        repository.save(mesure);
    }
}
