package org.example.vinany.weka;

import weka.core.Attribute;
import weka.core.Instances;
import weka.filters.Filter;
import weka.filters.unsupervised.attribute.Remove;
import weka.filters.unsupervised.instance.RemoveWithValues;

import java.util.List;

/** Filtres communs à la préparation des jeux d'entraînement. */
final class WekaFacebookClassification {

    static final List<String> COLONNES_RESULTATS = List.of(
            "vues", "reactions", "commentaires",
            "vues_classe", "reactions_classe", "commentaires_classe"
    );

    private WekaFacebookClassification() {
    }

    static Instances retirerNonApplicable(Instances data, String cible) throws Exception {
        int pos = data.attribute(cible).indexOfValue("non_applicable");
        if (pos < 0) return data;   // plus aucun post sans vues : rien à retirer
        RemoveWithValues filtre = new RemoveWithValues();
        int index = data.attribute(cible).index() + 1;
        int valeur = pos + 1;
        filtre.setOptions(weka.core.Utils.splitOptions("-C " + index + " -L " + valeur));
        filtre.setInputFormat(data);
        return Filter.useFilter(data, filtre);
    }

    static Instances retirerAutresCibles(Instances data, String cibleAGarder) throws Exception {
        StringBuilder indices = new StringBuilder();
        for (String col : COLONNES_RESULTATS) {
            if (col.equals(cibleAGarder)) continue;
            Attribute attr = data.attribute(col);
            if (attr != null) {
                if (indices.length() > 0) indices.append(",");
                indices.append(attr.index() + 1);
            }
        }
        if (indices.length() == 0) return data;

        Remove filtre = new Remove();
        filtre.setOptions(weka.core.Utils.splitOptions("-R " + indices));
        filtre.setInputFormat(data);
        return Filter.useFilter(data, filtre);
    }
}
