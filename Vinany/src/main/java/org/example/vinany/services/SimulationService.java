package org.example.vinany.services;

import lombok.extern.slf4j.Slf4j;
import org.example.vinany.dto.SimulationRequest;
import org.example.vinany.dto.SimulationResultat;
import org.example.vinany.services.ModelesPage.ModeleChoisi;
import org.example.vinany.weka.FacebookEncoder;
import org.example.vinany.weka.ModelQuality;
import org.springframework.stereotype.Service;
import weka.core.DenseInstance;
import weka.core.Instance;
import weka.core.Instances;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Service pour la simulation de publications Facebook et la prédiction
 * du nombre de réactions, de commentaires et de vues.
 */
@Slf4j
@Service
public class SimulationService {

    private final ModelesPage modeles;

    public SimulationService(ModelesPage modeles) {
        this.modeles = modeles;
    }

    public SimulationResultat simuler(UUID page, SimulationRequest request) {
        SimulationResultat resultat = new SimulationResultat();

        if (request == null) {
            request = new SimulationRequest();
        }

        Map<String, String> raw = request.toRawMap();
        Map<String, String> encode = FacebookEncoder.encodeRow(raw);
        String typePost = raw.getOrDefault("type_post", "photo");

        // Un choix invalide est refusé avant tout calcul (404 ou 422).
        Map<String, ModeleChoisi> choisis = modeles.choisir(page, ModelesPage.CIBLES, request.getModelesParCible());
        for (String cible : List.of("reactions_classe", "commentaires_classe")) {
            if (!choisis.containsKey(cible)) {
                resultat.setErreur("Aucun modèle trouvé pour '" + cible + "'. Veuillez d'abord exécuter l'entraînement (POST /entrainement/lancer).");
                resultat.setMessage("Échec de la simulation : modèle manquant.");
                return resultat;
            }
            if (choisis.get(cible).lot() == null) throw ModelesPage.dernierInutilisable(cible);
        }

        try {
            resultat.setReactions(predire("reactions_classe", choisis.get("reactions_classe"), encode));
            resultat.setCommentaires(predire("commentaires_classe", choisis.get("commentaires_classe"), encode));
            // post_media_view existe pour tous les types de posts, mais son modèle reste facultatif.
            resultat.setVues(predire("vues_classe", choisis.get("vues_classe"), encode));
            resultat.setMessage("Simulation calculée avec succès pour une publication de type '" + typePost + "'.");
        } catch (Exception e) {
            log.error("Prédiction interrompue : page {}", page, e);
            resultat.setErreur("La prédiction a échoué. Relancez l'entraînement si le problème persiste.");
            resultat.setMessage("Échec de la simulation.");
        }
        return resultat;
    }

    private SimulationResultat.PredictionDetail predire(
            String cible, ModeleChoisi choisi, Map<String, String> encode) throws Exception {

        SimulationResultat.PredictionDetail detail = new SimulationResultat.PredictionDetail();
        detail.setCible(cible);
        detail.setApplicable(true);

        if (choisi != null) detail.setModele(choisi.version());
        if (choisi == null || choisi.lot() == null) {
            detail.setClassePredite("inconnue");
            detail.setAvertissement(choisi == null ? "Modèle des " + ModelesPage.libelle(cible) + " non encore entraîné."
                    : ModelesPage.dernierInutilisable(cible).getMessage());
            return detail;
        }
        ModelQuality.Lot lot = choisi.lot();

        Instances entete = lot.entete;
        Instance inst = new DenseInstance(entete.numAttributes());
        inst.setDataset(entete);

        for (int i = 0; i < entete.numAttributes(); i++) {
            if (i == entete.classIndex()) {
                inst.setMissing(i);
            } else {
                String nomAttr = entete.attribute(i).name();
                Double contexte = ModelQuality.valeurContexte(entete, nomAttr);
                if (contexte != null) {
                    inst.setValue(i, contexte);
                } else {
                    String val = encode.get(nomAttr);
                    inst.setValue(i, val == null || val.isEmpty() ? 0 : Double.parseDouble(val));
                }
            }
        }

        double[] dist = lot.modele.distributionForInstance(inst);
        int best = 0;
        for (int i = 1; i < dist.length; i++) {
            if (dist[i] > dist[best]) best = i;
        }

        String classe = entete.classAttribute().value(best);
        double proba = dist[best] * 100;

        detail.setClassePredite(classe);
        detail.setProbabilite(Math.round(proba * 10.0) / 10.0);

        ModelQuality.Rapport rapport = lot.rapport;
        if (rapport != null) {
            detail.setFiabilite(rapport.verdict);
            if (rapport.fiable()) {
                detail.setAvertissement("");
            } else if (ModelQuality.INSUFFISANT.equals(rapport.verdict)) {
                detail.setAvertissement("[!] Données insuffisantes à l'entraînement : résultat purement indicatif.");
            } else {
                detail.setAvertissement("[!] Modèle pas meilleur que le hasard : ne pas s'y fier.");
            }
        } else {
            detail.setFiabilite("INCONNUE");
            detail.setAvertissement("(fiabilité inconnue : réentraîner)");
        }

        Map<String, Double> distMap = new LinkedHashMap<>();
        for (int i = 0; i < dist.length; i++) {
            String c = entete.classAttribute().value(i);
            if (!c.equals("non_applicable")) {
                distMap.put(c, Math.round(dist[i] * 1000.0) / 10.0);
            }
        }
        detail.setProbabilitesParClasse(distMap);
        detail.setReperes(reperes(rapport));

        return detail;
    }

    /** Tranche de chaque classe pour ce modèle (ex. « 0 à 16 réactions »). Rien pour un ancien modèle. */
    private Map<String, String> reperes(ModelQuality.Rapport rapport) {
        if (rapport == null) return null;
        Map<String, String> descriptions = rapport.descriptions();
        return descriptions.isEmpty() ? null : descriptions;
    }
}
