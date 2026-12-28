package org.example.vinany.weka;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Transforme une publication brute en variables numériques. Les bornes des classes sont dans {@link BornesDynamiques}. */
public class FacebookEncoder {

    static final List<String> TYPE_POST_CATEGORIES = List.of(
            "texte", "photo", "album", "video", "lien", "evenement"
    );
    static final String TYPE_POST_REFERENCE = "texte";

    static final List<String> JOUR_SEMAINE_CATEGORIES = List.of(
            "lundi", "mardi", "mercredi", "jeudi", "vendredi", "samedi", "dimanche"
    );
    static final String JOUR_SEMAINE_REFERENCE = "dimanche";

    static final List<String> BOOLEAN_COLUMNS = List.of(
            "contient_lien_externe", "contient_emoji", "contient_question"
    );

    static final List<String> NUMERIC_COLUMNS = List.of(
            "longueur_message", "nb_hashtags", "nb_tags",
            "nb_photos_album", "duree_video", "longueur_titre_video",
            "heure_publication",
            "jours_depuis_dernier_post", "nb_posts_7j", "nb_posts_30j",
            "vues", "reactions", "commentaires"
    );

    /**
     * Informations qui peuvent manquer sur une ancienne publication ou un ancien brouillon. Une valeur vide
     * reste absente pour le modèle, elle n'est jamais lue comme 0.
     */
    static final List<String> COLONNES_FACULTATIVES = colonnesFacultatives();

    private static List<String> colonnesFacultatives() {
        List<String> colonnes = new ArrayList<>(List.of("reel", "sponsorisee"));
        colonnes.addAll(StyleTexte.COLONNES);
        colonnes.addAll(TextesProches.colonnes());
        colonnes.addAll(NiveauPage.colonnes());
        colonnes.addAll(PremieresHeures.colonnes());
        return List.copyOf(colonnes);
    }

    /**
     * Plafond de {@code jours_depuis_dernier_post} : aligné sur l'horizon de {@code nb_posts_30j}.
     * Il sert aussi de valeur au tout premier post (pas de post précédent), identique à
     * l'entraînement et à la prédiction.
     */
    public static final int JOURS_DEPUIS_DERNIER_POST_MAX = 30;

    public static double encoderJoursDepuisDernierPost(Double jours) {
        if (jours == null || jours.isNaN() || jours < 0) return JOURS_DEPUIS_DERNIER_POST_MAX;
        return Math.min(jours, JOURS_DEPUIS_DERNIER_POST_MAX);
    }

    static String encodeRatioImage(String value) {
        if (value == null || value.isEmpty() || !value.contains(":")) return "0";
        try {
            String[] parts = value.split(":");
            double largeur = Double.parseDouble(parts[0]);
            double hauteur = Double.parseDouble(parts[1]);
            if (hauteur == 0 || largeur == 0) return "0";
            return String.valueOf(Math.log(largeur / hauteur));
        } catch (Exception e) {
            return "0";
        }
    }

    static String encodeBoolean(String value) {
        if (value == null || value.isEmpty()) return "0";
        String v = value.trim().toLowerCase();
        return (v.equals("true") || v.equals("oui") || v.equals("1") || v.equals("yes")) ? "1" : "0";
    }

    static String toNumeric(String value) {
        if (value == null || value.isEmpty()) return "0";
        try {
            double d = Double.parseDouble(value);
            if (d == Math.floor(d) && !Double.isInfinite(d)) {
                return String.valueOf((long) d);
            }
            return String.valueOf(d);
        } catch (NumberFormatException e) {
            return "0";
        }
    }

    public static Map<String, String> encodeRow(Map<String, String> row) {
        Map<String, String> encoded = new LinkedHashMap<>();

        for (Map.Entry<String, String> e : row.entrySet()) {
            String col = e.getKey();
            String val = e.getValue();

            if (col.equals("type_post")) {
                for (String cat : TYPE_POST_CATEGORIES) {
                    if (cat.equals(TYPE_POST_REFERENCE)) continue;
                    encoded.put("type_post_" + cat, val != null && val.equals(cat) ? "1" : "0");
                }

            } else if (col.equals("jour_semaine")) {
                String valLower = val == null ? "" : val.toLowerCase();
                for (String cat : JOUR_SEMAINE_CATEGORIES) {
                    if (cat.equals(JOUR_SEMAINE_REFERENCE)) continue;
                    encoded.put("jour_" + cat, valLower.equals(cat) ? "1" : "0");
                }

            } else if (col.equals("ratio_image")) {
                encoded.put("ratio_image", encodeRatioImage(val));

            } else if (col.equals("jours_depuis_dernier_post")) {
                Double jours = null;
                try {
                    if (val != null && !val.isBlank()) jours = Double.parseDouble(val);
                } catch (NumberFormatException ignored) {
                    // valeur illisible : traitée comme absente
                }
                encoded.put(col, toNumeric(String.valueOf(encoderJoursDepuisDernierPost(jours))));

            } else if (COLONNES_FACULTATIVES.contains(col)) {
                boolean booleen = col.equals("reel") || col.equals("sponsorisee");
                encoded.put(col, val == null || val.isBlank() ? "" : booleen ? encodeBoolean(val) : val);

            } else if (BOOLEAN_COLUMNS.contains(col)) {
                encoded.put(col, encodeBoolean(val));

            } else if (NUMERIC_COLUMNS.contains(col)) {
                encoded.put(col, toNumeric(val));

            } else {
                encoded.put(col, val);
            }
        }
        if (encoded.containsKey("longueur_message")) {
            encoded.put("sans_texte", encoded.get("longueur_message").equals("0") ? "1" : "0");
        }
        return encoded;
    }

    // ------------------------------------------------------------------ classes

    /** Noms des classes. Valeurs sans accent en base ; l'accent est ajouté à l'affichage. */
    public static final String FAIBLE = "faible";
    public static final String MOYEN = "moyen";
    public static final String ELEVE = "eleve";
    public static final List<String> ORDRE_CLASSES = List.of(FAIBLE, MOYEN, ELEVE);

    /** Trie faible, moyen, élevé quand ce sont bien ces classes ; sinon garde l'ordre reçu. */
    public static List<String> ordonnerClasses(java.util.Collection<String> valeurs) {
        if (!ORDRE_CLASSES.containsAll(valeurs)) return new ArrayList<>(valeurs);
        List<String> ordonnees = new ArrayList<>();
        for (String c : ORDRE_CLASSES) if (valeurs.contains(c)) ordonnees.add(c);
        return ordonnees;
    }
}
