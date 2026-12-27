package org.example.vinany.services;

import org.example.vinany.repositories.ModelesClassificationFacebookRepository;
import org.example.vinany.weka.ModelQuality;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/** Dernier modèle d'une page pour une cible. Jamais celui d'une autre page. */
@Component
public class ModelesPage {

    private final ModelesClassificationFacebookRepository modeles;

    public ModelesPage(ModelesClassificationFacebookRepository modeles) {
        this.modeles = modeles;
    }

    /** Renvoie null si la page n'a pas de modèle pour cette cible. */
    public ModelQuality.Lot dernier(UUID page, String cible) throws Exception {
        List<byte[]> binaires = modeles.binaires(page, cible, Limit.of(1));
        if (binaires.isEmpty() || binaires.get(0) == null || binaires.get(0).length == 0) return null;
        return ModelQuality.deserialiser(binaires.get(0));
    }
}
