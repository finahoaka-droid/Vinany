package org.example.vinany.specification;

import org.example.vinany.models.ModelesClassificationFacebook;
import org.example.vinany.models.dto.ModelesClassificationFacebookSearch;
import org.example.vinany.utils.WebUtils;
import org.springframework.data.jpa.domain.Specification;
import jakarta.persistence.criteria.Predicate;

import java.util.ArrayList;
import java.util.List;

public class ModelesClassificationFacebookSpecification {

    public static Specification<ModelesClassificationFacebook> filter(ModelesClassificationFacebookSearch object) {
        return (root, query, criteriaBuilder) -> {
            List<Predicate> predicates = new ArrayList<>();

            if(object.getId()!=null){
                predicates.add(
                    criteriaBuilder.equal(
                        root.get("id"), object.getId()
                    )
                );
            }

            WebUtils.addLikeIfPresent(criteriaBuilder, root.get("nomModele"), object.getNomModele(), predicates);
            WebUtils.addLikeIfPresent(criteriaBuilder, root.get("variableCible"), object.getVariableCible(), predicates);

            if(object.getAccuracy()!=null){
                predicates.add(
                    criteriaBuilder.equal(
                        root.get("accuracy"), object.getAccuracy()
                    )
                );
            }
            WebUtils.addInterval(criteriaBuilder, root.get("accuracy"), object.getAccuracyMin(), object.getAccuracyMax(), predicates);

            if(object.getDateEntrainement()!=null){
                predicates.add(
                    criteriaBuilder.equal(
                        root.get("dateEntrainement"), object.getDateEntrainement()
                    )
                );
            }
            WebUtils.addInterval(criteriaBuilder, root.get("dateEntrainement"), object.getDateEntrainementMin(), object.getDateEntrainementMax(), predicates);

            if(object.getModeleBinaire()!=null){
                predicates.add(
                    criteriaBuilder.equal(
                        root.get("modeleBinaire"), object.getModeleBinaire()
                    )
                );
            }

            return criteriaBuilder.and(predicates.toArray(new Predicate[predicates.size()]));
        };
    }
}

