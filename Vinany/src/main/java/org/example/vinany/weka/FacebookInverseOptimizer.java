package org.example.vinany.weka;

import weka.classifiers.Classifier;
import weka.core.DenseInstance;
import weka.core.Instance;
import weka.core.Instances;

import java.util.*;
import java.util.stream.Stream;

/**
 * Recherche les profils observés (en base) maximisant une combinaison de classes cibles.
 * Adapté du CLI FacebookInverseOptimizer pour le contexte Spring Boot :
 * les données observées sont lues depuis la base plutôt que depuis un fichier CSV.
 */
public class FacebookInverseOptimizer {

    static final List<String> FEATURES = Stream.of(List.of(
            "longueur_message", "nb_hashtags", "nb_tags",
            "contient_lien_externe", "contient_emoji", "contient_question",
            "type_post", "ratio_image", "nb_photos_album", "duree_video",
            "longueur_titre_video", "jour_semaine", "heure_publication",
            "jours_depuis_dernier_post", "nb_posts_7j", "nb_posts_30j",
            "reel", "sponsorisee"
    ), StyleTexte.COLONNES).flatMap(List::stream).toList();

    public static class Candidate {
        public final Map<String, String> raw;
        public final Map<String, String> encoded;
        public final double score;
        public final Map<String, Double> confidences;

        public Candidate(Map<String, String> raw, Map<String, String> encoded,
                         double score, Map<String, Double> confidences) {
            this.raw = raw;
            this.encoded = encoded;
            this.score = score;
            this.confidences = confidences;
        }
    }

    /** Déduplique les profils bruts selon les features. */
    public static List<Map<String, String>> deduplicate(List<Map<String, String>> rows) {
        List<Map<String, String>> candidates = new ArrayList<>();
        Set<String> seen = new LinkedHashSet<>();
        for (Map<String, String> row : rows) {
            Map<String, String> raw = new LinkedHashMap<>();
            for (String feature : FEATURES) raw.put(feature, row.getOrDefault(feature, ""));
            String key = String.join("\u001f", raw.values());
            if (seen.add(key)) candidates.add(raw);
        }
        return candidates;
    }

    /** Ligne Weka d'un brouillon encodé. Une information facultative inconnue reste absente, jamais lue comme 0. */
    public static Instance instanceFrom(Instances header, Map<String, String> encoded) {
        Instance instance = new DenseInstance(header.numAttributes());
        instance.setDataset(header);
        for (int i = 0; i < header.numAttributes(); i++) {
            if (i == header.classIndex()) {
                instance.setMissing(i);
            } else {
                String nom = header.attribute(i).name();
                Double contexte = ModelQuality.valeurContexte(header, nom);
                if (contexte != null) {
                    instance.setValue(i, contexte);
                } else {
                    String value = encoded.get(nom);
                    boolean vide = value == null || value.isEmpty();
                    if (vide && FacebookEncoder.COLONNES_FACULTATIVES.contains(nom)) instance.setMissing(i);
                    else instance.setValue(i, vide ? 0 : Double.parseDouble(value));
                }
            }
        }
        return instance;
    }

    /** Encode un profil brut et le place au niveau actuel de la page. */
    public static Map<String, String> encoder(Map<String, String> raw, NiveauPage.Instantane niveau) {
        return niveau.completer(FacebookEncoder.encodeRow(raw), raw.getOrDefault("type_post", ""));
    }

    /** Probabilité de chaque classe voulue pour un profil brut donné. */
    public static Map<String, Double> probabilities(Map<String, String> raw,
                                                     Map<String, Classifier> models,
                                                     Map<String, Instances> headers,
                                                     Map<String, String> targets,
                                                     NiveauPage.Instantane niveau) throws Exception {
        Map<String, String> encoded = encoder(raw, niveau);
        Map<String, Double> result = new LinkedHashMap<>();

        for (Map.Entry<String, String> target : targets.entrySet()) {
            String name = target.getKey();
            Instances header = headers.get(name);
            Classifier model = models.get(name);
            if (header == null || model == null) continue;

            int classIndex = header.classAttribute().indexOfValue(target.getValue());
            double probability = 0;
            if (classIndex >= 0) {
                double[] distribution = model.distributionForInstance(instanceFrom(header, encoded));
                probability = classIndex < distribution.length ? distribution[classIndex] : 0;
            }
            result.put(name, probability);
        }
        return result;
    }

    static Candidate evaluate(Map<String, String> raw,
                              Map<String, Classifier> models,
                              Map<String, Instances> headers,
                              Map<String, String> targets,
                              NiveauPage.Instantane niveau) throws Exception {
        Map<String, String> encoded = encoder(raw, niveau);
        Map<String, Double> confidences = new LinkedHashMap<>();
        double logScore = 0;
        int objectives = 0;

        for (Map.Entry<String, String> target : targets.entrySet()) {
            String targetName = target.getKey();
            String requestedClass = target.getValue();
            Instances header = headers.get(targetName);
            Classifier model = models.get(targetName);
            if (header == null || model == null) continue;

            if (targetName.equals("vues_classe")
                    && !raw.getOrDefault("type_post", "").equals("video")
                    && !raw.getOrDefault("type_post", "").equals("album")) {
                return null;
            }

            int classIndex = header.classAttribute().indexOfValue(requestedClass);
            if (classIndex < 0) return null;

            Instance instance = instanceFrom(header, encoded);
            double[] distribution = model.distributionForInstance(instance);
            double confidence = classIndex < distribution.length ? distribution[classIndex] : 0;
            if (confidence <= 0) return null;
            confidences.put(targetName, confidence);
            logScore += Math.log(confidence);
            objectives++;
        }

        return objectives == 0 ? null : new Candidate(raw, encoded,
                Math.exp(logScore / objectives), confidences);
    }

    /** Évalue et trie les candidats par score conjoint décroissant. */
    public static List<Candidate> recommend(List<Map<String, String>> rawCandidates,
                                             Map<String, Classifier> models,
                                             Map<String, Instances> headers,
                                             Map<String, String> targets,
                                             NiveauPage.Instantane niveau) throws Exception {
        List<Candidate> results = new ArrayList<>();
        for (Map<String, String> raw : rawCandidates) {
            Candidate candidate = evaluate(raw, models, headers, targets, niveau);
            if (candidate != null) results.add(candidate);
        }
        results.sort(Comparator.comparingDouble((Candidate c) -> c.score).reversed()
                .thenComparing(c -> c.raw.getOrDefault("type_post", ""))
                .thenComparing(c -> c.raw.getOrDefault("heure_publication", "")));
        return results;
    }
}
