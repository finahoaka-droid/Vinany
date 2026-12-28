package org.example.vinany.weka;

import weka.classifiers.Classifier;
import weka.core.Instances;

import java.util.*;

/**
 * Moteur de suggestions : à partir d'un brouillon de publication et d'un objectif de classes,
 * compare avec les publications observées les plus proches et propose des modifications
 * vérifiées par les modèles Weka.
 */
public class FacebookSuggestionEngine {

    public static final double FLOOR = 0.01;
    public static final int NB_REFERENCES = 5;
    public static final double RATIO_REFERENCE = 0.5;
    public static final double GAIN_MIN = 0.03;

    static final Set<String> BOOLEENS = Set.of(
            "contient_lien_externe", "contient_emoji", "contient_question", "reel");
    static final Set<String> NUMERIQUES = Set.of(
            "longueur_message", "nb_hashtags", "nb_tags", "nb_photos_album", "duree_video",
            "longueur_titre_video", "heure_publication", "jours_depuis_dernier_post",
            "nb_posts_7j", "nb_posts_30j", "nb_sauts_ligne");
    static final List<String> MODIFIABLES = List.of(
            "longueur_message", "nb_hashtags", "nb_tags",
            "contient_lien_externe", "contient_emoji", "contient_question",
            "nb_sauts_ligne",
            "ratio_image", "nb_photos_album", "duree_video", "longueur_titre_video", "reel",
            "jour_semaine", "heure_publication",
            "jours_depuis_dernier_post", "nb_posts_7j", "nb_posts_30j");

    public static class Suggestion {
        public final String feature;
        public final String valeur;
        public final String texte;
        public final double scoreApres;
        public final double gain;

        public Suggestion(String feature, String valeur, String texte, double scoreApres, double gain) {
            this.feature = feature;
            this.valeur = valeur;
            this.texte = texte;
            this.scoreApres = scoreApres;
            this.gain = gain;
        }
    }

    public static class Result {
        public Map<String, Double> probasActuelles;
        public double scoreActuel;
        public List<Map<String, String>> references = new ArrayList<>();
        public double scoreReference;
        public boolean referenceComplete;
        public List<Suggestion> suggestions = new ArrayList<>();
        public Map<String, String> brouillonAmeliore;
        public Map<String, Double> probasAmeliorees;
        public double scoreAmeliore;
    }

    private static class Observe {
        final Map<String, String> raw;
        final double score;
        Observe(Map<String, String> raw, double score) { this.raw = raw; this.score = score; }
    }

    public static double score(Map<String, Double> probabilites) {
        if (probabilites.isEmpty()) return 0;
        double somme = 0;
        for (double p : probabilites.values()) somme += Math.log(Math.max(p, FLOOR));
        return Math.exp(somme / probabilites.size());
    }

    public static Result analyser(Map<String, String> brouillon,
                                   List<Map<String, String>> observes,
                                   Map<String, Classifier> models,
                                   Map<String, Instances> headers,
                                   Map<String, String> cibles,
                                   NiveauPage.Instantane niveau) throws Exception {
        Result r = new Result();
        r.probasActuelles = FacebookInverseOptimizer.probabilities(brouillon, models, headers, cibles, niveau);
        r.scoreActuel = score(r.probasActuelles);

        // 1. Publications observées les plus proches de l'objectif
        List<Observe> classes = new ArrayList<>();
        Map<Map<String, String>, Map<String, Double>> probasObserves = new LinkedHashMap<>();
        for (Map<String, String> obs : observes) {
            Map<String, Double> probas = FacebookInverseOptimizer.probabilities(obs, models, headers, cibles, niveau);
            probasObserves.put(obs, probas);
            classes.add(new Observe(obs, score(probas)));
        }
        classes.sort(Comparator.comparingDouble((Observe o) -> o.score).reversed());
        if (classes.isEmpty() || classes.get(0).score <= FLOOR + 1e-9) return r;

        r.scoreReference = classes.get(0).score;
        r.referenceComplete = probasObserves.get(classes.get(0).raw).values().stream().allMatch(p -> p > 0);
        for (Observe o : classes) {
            if (r.references.size() >= NB_REFERENCES || o.score < r.scoreReference * RATIO_REFERENCE) break;
            r.references.add(o.raw);
        }

        // 2. Une suggestion par différence avec les références
        String typeActuel = brouillon.getOrDefault("type_post", "");
        String typeRef = mode(r.references, "type_post");
        if (!typeRef.isEmpty() && !typeRef.equals(typeActuel)) {
            Map<String, String> modif = avecType(brouillon, typeRef, r.references);
            r.suggestions.add(verifier("type_post", typeRef,
                    "Publier plutôt en " + typeRef + " (actuellement " + typeActuel + ")",
                    modif, r, models, headers, cibles, niveau));
        }
        for (String feature : MODIFIABLES) {
            if (!applicable(feature, typeActuel)) continue;
            String propose = valeurReference(feature, r.references);
            String actuel = brouillon.getOrDefault(feature, "");
            // Information absente du brouillon : on ne peut pas dire qu'elle diffère.
            if (actuel.isBlank() && FacebookEncoder.COLONNES_FACULTATIVES.contains(feature)) continue;
            if (propose.isEmpty() || memeValeur(feature, actuel, propose)) continue;
            Map<String, String> modif = avecValeur(brouillon, feature, propose);
            r.suggestions.add(verifier(feature, propose, texte(feature, actuel, propose),
                    modif, r, models, headers, cibles, niveau));
        }
        r.suggestions.sort(Comparator.comparingDouble((Suggestion s) -> s.gain).reversed());

        // 3. Effet cumulé des suggestions utiles
        Map<String, String> combine = new LinkedHashMap<>(brouillon);
        boolean modifie = false;
        for (Suggestion s : r.suggestions) {
            if (s.gain <= GAIN_MIN) continue;
            if (s.feature.equals("type_post")) {
                combine = avecType(combine, s.valeur, r.references);
                modifie = true;
            } else if (applicable(s.feature, combine.getOrDefault("type_post", ""))) {
                combine = avecValeur(combine, s.feature, s.valeur);
                modifie = true;
            }
        }
        if (modifie) {
            Map<String, Double> probas = FacebookInverseOptimizer.probabilities(combine, models, headers, cibles, niveau);
            double sc = score(probas);
            if (sc > r.scoreActuel) {
                r.brouillonAmeliore = combine;
                r.probasAmeliorees = probas;
                r.scoreAmeliore = sc;
            }
        }
        return r;
    }

    private static Suggestion verifier(String feature, String valeur, String texte,
                                        Map<String, String> modif, Result r,
                                        Map<String, Classifier> models,
                                        Map<String, Instances> headers,
                                        Map<String, String> cibles,
                                        NiveauPage.Instantane niveau) throws Exception {
        double apres = score(FacebookInverseOptimizer.probabilities(modif, models, headers, cibles, niveau));
        return new Suggestion(feature, valeur, texte, apres, apres - r.scoreActuel);
    }

    static boolean applicable(String feature, String type) {
        return switch (feature) {
            case "nb_photos_album" -> type.equals("album");
            case "duree_video", "longueur_titre_video", "reel" -> type.equals("video");
            case "ratio_image" -> !type.equals("texte") && !type.equals("evenement");
            default -> true;
        };
    }

    static String valeurReference(String feature, List<Map<String, String>> refs) {
        if (BOOLEENS.contains(feature)) {
            if (refs.stream().allMatch(m -> m.getOrDefault(feature, "").isBlank())) return "";
            long vrais = refs.stream().filter(m -> estVrai(m.getOrDefault(feature, ""))).count();
            return vrais * 2 > refs.size() ? "true" : "false";
        }
        if (NUMERIQUES.contains(feature)) {
            List<Double> valeurs = new ArrayList<>();
            for (Map<String, String> m : refs) {
                String v = m.getOrDefault(feature, "");
                if (v.isBlank()) continue;
                try { valeurs.add(Double.parseDouble(v.replace(',', '.'))); } catch (NumberFormatException ignored) {}
            }
            if (valeurs.isEmpty()) return "";
            valeurs.sort(Double::compare);
            int n = valeurs.size();
            double mediane = n % 2 == 1 ? valeurs.get(n / 2) : (valeurs.get(n / 2 - 1) + valeurs.get(n / 2)) / 2;
            return String.valueOf(Math.round(mediane));
        }
        return mode(refs, feature);
    }

    static String mode(List<Map<String, String>> refs, String feature) {
        Map<String, Integer> compte = new LinkedHashMap<>();
        for (Map<String, String> m : refs) {
            String v = m.getOrDefault(feature, "");
            if (!v.isBlank()) compte.merge(v, 1, Integer::sum);
        }
        String meilleur = "";
        int max = 0;
        for (Map.Entry<String, Integer> e : compte.entrySet()) {
            if (e.getValue() > max) { max = e.getValue(); meilleur = e.getKey(); }
        }
        return meilleur;
    }

    /** Change une caractéristique, et celle qui en dépend directement. */
    static Map<String, String> avecValeur(Map<String, String> base, String feature, String valeur) {
        Map<String, String> m = new LinkedHashMap<>(base);
        m.put(feature, valeur);
        if (feature.equals("contient_emoji") && !m.getOrDefault("nb_emojis", "").isBlank()) {
            m.put("nb_emojis", estVrai(valeur) ? String.valueOf(Math.max(1, nombre(m.get("nb_emojis")))) : "0");
        }
        return m;
    }

    static Map<String, String> avecType(Map<String, String> base, String type, List<Map<String, String>> refs) {
        Map<String, String> m = new LinkedHashMap<>(base);
        Map<String, String> modele = null;
        for (Map<String, String> ref : refs) {
            if (ref.getOrDefault("type_post", "").equals(type)) { modele = ref; break; }
        }
        m.put("type_post", type);
        m.put("reel", !applicable("reel", type) ? "false" : valeurOuDefaut(modele, "reel", "false"));
        m.put("ratio_image", !applicable("ratio_image", type) ? ""
                : modele != null ? modele.getOrDefault("ratio_image", "") : base.getOrDefault("ratio_image", ""));
        m.put("nb_photos_album", !applicable("nb_photos_album", type) ? "" : valeurOuDefaut(modele, "nb_photos_album", "2"));
        m.put("duree_video", !applicable("duree_video", type) ? "" : valeurOuDefaut(modele, "duree_video", "30"));
        m.put("longueur_titre_video", !applicable("longueur_titre_video", type) ? "" : valeurOuDefaut(modele, "longueur_titre_video", "0"));
        return m;
    }

    private static String valeurOuDefaut(Map<String, String> modele, String feature, String defaut) {
        String v = modele == null ? "" : modele.getOrDefault(feature, "");
        return v.isBlank() ? defaut : v;
    }

    static boolean estVrai(String s) {
        String v = s == null ? "" : s.trim().toLowerCase();
        return v.equals("true") || v.equals("oui") || v.equals("1") || v.equals("yes");
    }

    static double nombre(String s) {
        try { return s == null || s.isBlank() ? 0 : Double.parseDouble(s.trim().replace(',', '.')); }
        catch (NumberFormatException e) { return 0; }
    }

    static boolean memeValeur(String feature, String a, String b) {
        if (BOOLEENS.contains(feature)) return estVrai(a) == estVrai(b);
        if (NUMERIQUES.contains(feature)) return Math.round(nombre(a)) == Math.round(nombre(b));
        return a != null && a.trim().equalsIgnoreCase(b.trim());
    }

    static String texte(String feature, String actuel, String propose) {
        long a = Math.round(nombre(actuel));
        long n = Math.round(nombre(propose));
        return switch (feature) {
            case "longueur_message" -> (n > a ? "Allonger" : "Raccourcir") + " la légende à environ " + n + " caractères (actuellement " + a + ")";
            case "nb_hashtags" -> a == 0 ? "Ajouter " + n + " hashtag(s)" : "Utiliser " + n + " hashtag(s) (actuellement " + a + ")";
            case "nb_tags" -> a == 0 ? "Taguer " + n + " personne(s) ou page(s)" : "Taguer " + n + " personne(s) ou page(s) (actuellement " + a + ")";
            case "contient_lien_externe" -> estVrai(propose) ? "Ajouter un lien externe" : "Retirer le lien externe";
            case "contient_emoji" -> estVrai(propose) ? "Ajouter un emoji" : "Retirer les emojis";
            case "contient_question" -> estVrai(propose) ? "Poser une question dans la légende" : "Éviter la question dans la légende";
            case "nb_sauts_ligne" -> "Utiliser environ " + n + " retour(s) à la ligne (actuellement " + a + ")";
            case "reel" -> estVrai(propose) ? "Publier la vidéo en reel" : "Publier une vidéo classique plutôt qu'un reel";
            case "ratio_image" -> "Utiliser une image au ratio " + propose + " (actuellement " + (actuel == null || actuel.isBlank() ? "non précisé" : actuel) + ")";
            case "nb_photos_album" -> "Mettre environ " + n + " photos dans l'album (actuellement " + a + ")";
            case "duree_video" -> "Viser une vidéo d'environ " + n + " secondes (actuellement " + a + ")";
            case "longueur_titre_video" -> "Viser un titre de vidéo d'environ " + n + " caractères (actuellement " + a + ")";
            case "jour_semaine" -> "Publier plutôt le " + propose + " (actuellement " + actuel + ")";
            case "heure_publication" -> "Publier vers " + n + "h (actuellement " + a + "h)";
            case "jours_depuis_dernier_post" -> "Attendre environ " + n + " jour(s) depuis le dernier post (actuellement " + a + ")";
            case "nb_posts_7j" -> "Viser environ " + n + " post(s) sur les 7 derniers jours (actuellement " + a + ")";
            case "nb_posts_30j" -> "Viser environ " + n + " post(s) sur les 30 derniers jours (actuellement " + a + ")";
            default -> feature + " : " + propose + " (actuellement " + actuel + ")";
        };
    }
}
