package org.example.vinany.services;

import lombok.extern.slf4j.Slf4j;
import org.example.vinany.dto.VersionModele;
import org.example.vinany.exception.CompteException;
import org.example.vinany.models.ModelesClassificationFacebook;
import org.example.vinany.repositories.ModelesClassificationFacebookRepository;
import org.example.vinany.weka.ModelQuality;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/** Versions des modèles d'une page. Jamais celles d'une autre page. */
@Slf4j
@Component
public class ModelesPage {

    public static final List<String> CIBLES = List.of("reactions_classe", "commentaires_classe", "vues_classe");

    private final ModelesClassificationFacebookRepository modeles;
    private final TransactionTemplate transaction;

    public ModelesPage(ModelesClassificationFacebookRepository modeles, PlatformTransactionManager transactions) {
        this.modeles = modeles;
        this.transaction = new TransactionTemplate(transactions);
    }

    /** Version retenue pour une cible. Le lot est nul si le dernier modèle ne peut plus prédire. */
    public record ModeleChoisi(VersionModele version, ModelQuality.Lot lot) {
    }

    /** Toutes les versions, la plus récente en premier. Une version jamais vérifiée l'est à cette occasion. */
    public List<VersionModele> versions(UUID page) {
        List<VersionModele> versions = modeles.versions(page);
        List<Integer> aVerifier = versions.stream()
                .filter(v -> ModelesClassificationFacebook.NON_VERIFIE.equals(v.compatibilite()))
                .map(VersionModele::id).toList();
        if (aVerifier.isEmpty()) return versions;
        aVerifier.forEach(id -> transaction.executeWithoutResult(t -> modeles.findByIdAndRattachementId(id, page)
                .ifPresent(m -> FicheModele.remplir(m, lire(m.getId(), m.getModeleBinaire())))));
        return modeles.versions(page);
    }

    /**
     * Choisit un modèle par cible en une seule lecture : la version demandée, sinon la dernière.
     * Une version demandée qui ne convient pas est refusée, jamais remplacée. Une cible sans modèle est absente du résultat.
     */
    public Map<String, ModeleChoisi> choisir(UUID page, Collection<String> cibles, Map<String, Integer> demandes) {
        Map<String, Integer> voulus = demandes == null ? Map.of() : demandes;
        for (String cible : voulus.keySet()) {
            if (!CIBLES.contains(cible)) {
                throw refus(HttpStatus.UNPROCESSABLE_ENTITY, "CIBLE_INCONNUE", "Une des cibles demandées n'existe pas.");
            }
        }
        List<VersionModele> versions = versions(page);
        Map<String, VersionModele> retenues = new LinkedHashMap<>();
        for (String cible : cibles) {
            Integer id = voulus.get(cible);
            VersionModele v = id == null
                    ? versions.stream().filter(x -> x.cible().equals(cible)).findFirst().orElse(null)
                    : demandee(versions, cible, id);
            if (v != null) retenues.put(cible, v);
        }
        Map<String, ModeleChoisi> choisis = new LinkedHashMap<>();
        retenues.forEach((cible, v) -> {
            ModelQuality.Lot lot = v.utilisable() ? lire(v.id(), binaire(page, v.id())) : null;
            if (FicheModele.estUtilisable(lot, cible)) {
                choisis.put(cible, new ModeleChoisi(v, lot));
            } else if (voulus.get(cible) != null) {
                throw refus(HttpStatus.UNPROCESSABLE_ENTITY, "MODELE_INCOMPATIBLE", "Le modèle choisi pour les "
                        + libelle(cible) + " vient d'un ancien format et ne peut plus prédire. Choisissez-en un autre.");
            } else {
                choisis.put(cible, new ModeleChoisi(v.incompatible(), null));
            }
        });
        return choisis;
    }

    /** Refus à lever quand le dernier modèle d'une cible nécessaire est inutilisable. */
    public static CompteException dernierInutilisable(String cible) {
        return refus(HttpStatus.UNPROCESSABLE_ENTITY, "MODELE_INUTILISABLE", "Le dernier modèle des " + libelle(cible)
                + " ne peut plus être lu. Choisissez une autre version ou relancez un entraînement.");
    }

    public static String libelle(String cible) {
        return switch (cible) {
            case "reactions_classe" -> "réactions";
            case "commentaires_classe" -> "commentaires";
            case "vues_classe" -> "vues";
            default -> cible;
        };
    }

    private static VersionModele demandee(List<VersionModele> versions, String cible, Integer id) {
        VersionModele v = versions.stream().filter(x -> Objects.equals(x.id(), id)).findFirst()
                .orElseThrow(() -> refus(HttpStatus.NOT_FOUND, "MODELE_INTROUVABLE", "Le modèle choisi pour les "
                        + libelle(cible) + " n'existe plus sur cette page. Rechargez la liste, puis recommencez."));
        if (!v.cible().equals(cible)) {
            throw refus(HttpStatus.UNPROCESSABLE_ENTITY, "MODELE_AUTRE_CIBLE", "Le modèle choisi pour les "
                    + libelle(cible) + " prédit les " + libelle(v.cible()) + ".");
        }
        return v;
    }

    private byte[] binaire(UUID page, Integer id) {
        List<byte[]> trouves = modeles.binaire(page, id);
        return trouves.isEmpty() ? null : trouves.get(0);
    }

    private static ModelQuality.Lot lire(Integer id, byte[] binaire) {
        if (binaire == null || binaire.length == 0) return null;
        try {
            return ModelQuality.deserialiser(binaire);
        } catch (Exception | LinkageError illisible) {
            log.warn("Modèle {} illisible : {}", id, illisible.getClass().getSimpleName());
            return null;
        }
    }

    private static CompteException refus(HttpStatus statut, String code, String message) {
        return new CompteException(statut, code, message);
    }
}
