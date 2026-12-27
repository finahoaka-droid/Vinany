package org.example.vinany.weka;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class FacebookEncoder {

    /** Transforme le CSV brut en variables numériques et classes d'apprentissage. */
    /** À augmenter si l'encodage change : chaque entraînement enregistre la version utilisée. */
    public static final String VERSION = "1";

    static final String INPUT_FILE = "output/features_facebook.csv";
    static final String OUTPUT_FILE = "output/features_facebook_encoded.csv";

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

    static List<Map<String, String>> readCsv(String filename) throws IOException {
        List<Map<String, String>> rows = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new FileReader(filename, StandardCharsets.UTF_8))) {
            String headerLine = reader.readLine();
            if (headerLine == null) return rows;
            List<String> headers = splitCsvLine(headerLine);

            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isEmpty()) continue;
                List<String> values = splitCsvLine(line);
                Map<String, String> row = new LinkedHashMap<>();
                for (int i = 0; i < headers.size() && i < values.size(); i++) {
                    row.put(headers.get(i), unquote(values.get(i)));
                }
                rows.add(row);
            }
        }
        return rows;
    }

    static String unquote(String value) {
        if (value == null || value.length() < 2
                || value.charAt(0) != '"' || value.charAt(value.length() - 1) != '"') {
            return value;
        }
        return value.substring(1, value.length() - 1).replace("\"\"", "\"");
    }

    static List<String> splitCsvLine(String line) {
        List<String> result = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;

        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '"') {
                if (inQuotes && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    current.append('"');
                    i++;
                } else {
                    inQuotes = !inQuotes;
                }
            } else if (c == ',' && !inQuotes) {
                result.add(current.toString());
                current.setLength(0);
            } else {
                current.append(c);
            }
        }
        result.add(current.toString());
        return result;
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

            } else if (BOOLEAN_COLUMNS.contains(col)) {
                encoded.put(col, encodeBoolean(val));

            } else if (NUMERIC_COLUMNS.contains(col)) {
                encoded.put(col, toNumeric(val));

            } else {
                encoded.put(col, val);
            }
        }
        return encoded;
    }

    public static double percentile(List<Double> triee, double p) {
        int index = (int) Math.floor(p * (triee.size() - 1));
        return triee.get(index);
    }

    // ------------------------------------------------------------------ classes

    /** Noms des classes. Valeurs sans accent en base ; l'accent est ajouté à l'affichage. */
    public static final String FAIBLE = "faible";
    public static final String MOYEN = "moyen";
    public static final String ELEVE = "eleve";
    public static final List<String> ORDRE_CLASSES = List.of(FAIBLE, MOYEN, ELEVE);

    /** Classe binaire : faible jusqu'au seuil inclus, élevé au-dessus. */
    public static String classifierBinaire(double valeur, double seuil) {
        return valeur <= seuil ? FAIBLE : ELEVE;
    }

    /** Réactions : faible jusqu'à la médiane incluse, élevé au-dessus (deux classes de taille proche). */
    public static String classifierReactions(double valeur, double seuil) {
        return classifierBinaire(valeur, seuil);
    }

    /** Seuil des réactions : médiane des valeurs triées. */
    public static double seuilReactions(List<Double> reactionsTriees) {
        return percentile(reactionsTriees, 0.5);
    }

    /** Commentaires : faible jusqu'au seuil inclus, élevé au-dessus. */
    public static String classifierCommentaires(double valeur, double seuil) {
        return classifierBinaire(valeur, seuil);
    }

    /**
     * Seuil des commentaires : médiane des posts qui ont au moins un commentaire (0 s'il n'y en a aucun).
     * « 0 contre 1 ou plus » n'était pas stable : la part de posts commentés change avec l'époque, et
     * la règle naïve « même classe que les posts récents » battait tout modèle. Séparer les posts
     * peu commentés des posts beaucoup commentés parmi ceux qui ont une réaction écrite est plus stable.
     */
    public static double seuilCommentaires(List<Double> commentairesTries) {
        List<Double> positifs = new ArrayList<>();
        for (double v : commentairesTries) if (v > 0) positifs.add(v);
        if (positifs.isEmpty()) return 0;
        positifs.sort(Double::compareTo);
        return percentile(positifs, 0.5);
    }

    /**
     * Seuils automatiques des vues : 33 % et 66 % des posts vidéo/album (3 classes).
     * Les seuils nuls ou en double sont écartés, ce qui réduit le nombre de classes
     * quand les données ne permettent pas de séparer 3 groupes.
     */
    public static List<Long> seuilsVues(List<Double> vuesTriees) {
        List<Long> seuils = new ArrayList<>();
        if (vuesTriees.isEmpty()) return seuils;
        for (double p : new double[]{0.33, 0.66}) {
            long seuil = (long) percentile(vuesTriees, p);
            if (seuil > 0 && (seuils.isEmpty() || seuil > seuils.get(seuils.size() - 1))) seuils.add(seuil);
        }
        return seuils;
    }

    /** Noms des classes selon le nombre de seuils : 0 -> moyen ; 1 -> faible, élevé ; 2 -> faible, moyen, élevé. */
    static List<String> nomsVues(int nbSeuils) {
        return switch (nbSeuils) {
            case 0 -> List.of(MOYEN);
            case 1 -> List.of(FAIBLE, ELEVE);
            default -> List.of(FAIBLE, MOYEN, ELEVE);
        };
    }

    /** Classe de vues selon des seuils croissants. */
    public static String classifierVues(double valeur, List<Long> seuils) {
        int i = 0;
        while (i < seuils.size() && valeur >= seuils.get(i)) i++;
        return nomsVues(seuils.size()).get(i);
    }

    // ------------------------------------------------------------------ tranches de chaque classe

    private static String plage(long min, long max) {
        return min == max ? String.valueOf(min) : min + "-" + max;
    }

    /** Tranches binaires, ex. {faible="0-16", eleve="17+"}. */
    public static Map<String, String> decrireBinaire(double seuil) {
        long s = (long) seuil;
        Map<String, String> tranches = new LinkedHashMap<>();
        tranches.put(FAIBLE, plage(0, s));
        tranches.put(ELEVE, (s + 1) + "+");
        return tranches;
    }

    /** Tranches des réactions, ex. {faible="0-25", eleve="26+"}. */
    public static Map<String, String> decrireReactions(double seuil) {
        return decrireBinaire(seuil);
    }

    /** Tranches des vues pour les seuils donnés. */
    public static Map<String, String> decrireVues(List<Long> seuils) {
        Map<String, String> tranches = new LinkedHashMap<>();
        List<String> noms = nomsVues(seuils.size());
        for (int i = 0; i < noms.size(); i++) {
            long min = i == 0 ? 0 : seuils.get(i - 1);
            boolean derniere = i == noms.size() - 1;
            tranches.put(noms.get(i), derniere ? min + "+" : plage(min, seuils.get(i) - 1));
        }
        return tranches;
    }

    public static Map<String, String> decrireCommentaires(double seuil) {
        return decrireBinaire(seuil);
    }

    /**
     * Classe d'une mesure selon des tranches enregistrées, ex. {faible="0-16", eleve="17+"}.
     * {@code null} si aucune ne la contient.
     */
    public static String classerSelonTranches(double valeur, Map<String, String> tranches) {
        for (Map.Entry<String, String> t : tranches.entrySet()) {
            String plage = t.getValue();
            boolean ouverte = plage.endsWith("+");
            String[] bornes = (ouverte ? plage.substring(0, plage.length() - 1) : plage).split("-");
            long min = Long.parseLong(bornes[0]);
            if (valeur >= min && (ouverte || valeur <= Long.parseLong(bornes[bornes.length - 1]))) return t.getKey();
        }
        return null;
    }

    /** Trie faible, moyen, élevé quand ce sont bien ces classes ; sinon garde l'ordre reçu. */
    public static List<String> ordonnerClasses(java.util.Collection<String> valeurs) {
        if (!ORDRE_CLASSES.containsAll(valeurs)) return new ArrayList<>(valeurs);
        List<String> ordonnees = new ArrayList<>();
        for (String c : ORDRE_CLASSES) if (valeurs.contains(c)) ordonnees.add(c);
        return ordonnees;
    }

    static void writeCsv(List<Map<String, String>> rows, String filename) throws IOException {
        if (rows.isEmpty()) {
            System.out.println("Aucune ligne à encoder.");
            return;
        }
        try (FileWriter writer = new FileWriter(filename, StandardCharsets.UTF_8)) {
            List<String> headers = new ArrayList<>(rows.get(0).keySet());
            writer.write(String.join(",", headers) + "\n");
            for (Map<String, String> row : rows) {
                List<String> values = new ArrayList<>();
                for (String h : headers) values.add(row.getOrDefault(h, ""));
                writer.write(String.join(",", values) + "\n");
            }
        }
    }

    public static void main(String[] args) throws IOException {
        List<Map<String, String>> rawRows = readCsv(INPUT_FILE);
        System.out.println(rawRows.size() + " lignes chargées depuis " + INPUT_FILE);

        List<Map<String, String>> encodedRows = new ArrayList<>();
        for (Map<String, String> row : rawRows) {
            encodedRows.add(encodeRow(row));
        }
        List<Double> reactionsTriees = new ArrayList<>();
        for (Map<String, String> row : encodedRows) reactionsTriees.add(Double.parseDouble(row.get("reactions")));
        reactionsTriees.sort(Double::compareTo);
        double seuilReactions = seuilReactions(reactionsTriees);
        List<Double> commentairesTries = new ArrayList<>();
        for (Map<String, String> row : encodedRows) commentairesTries.add(Double.parseDouble(row.get("commentaires")));
        commentairesTries.sort(Double::compareTo);
        double seuilCommentaires = seuilCommentaires(commentairesTries);

        List<Double> vuesTriees = new ArrayList<>();
        for (int i = 0; i < rawRows.size(); i++) {
            String vuesRaw = rawRows.get(i).get("vues");
            if (vuesRaw != null && !vuesRaw.isEmpty()) {
                vuesTriees.add(Double.parseDouble(encodedRows.get(i).get("vues")));
            }
        }
        vuesTriees.sort(Double::compareTo);
        List<Long> seuilsVues = seuilsVues(vuesTriees);

        System.out.println("Seuil reactions : faible <= " + seuilReactions + " < eleve");
        System.out.println("Seuil commentaires : faible <= " + seuilCommentaires + " < eleve");
        System.out.println("Seuils vues (33 % et 66 % de " + vuesTriees.size() + " posts vidéo/album) : " + seuilsVues);

        for (int i = 0; i < encodedRows.size(); i++) {
            Map<String, String> row = encodedRows.get(i);

            double reactions = Double.parseDouble(row.get("reactions"));
            row.put("reactions_classe", classifierReactions(reactions, seuilReactions));

            double commentaires = Double.parseDouble(row.get("commentaires"));
            row.put("commentaires_classe", classifierCommentaires(commentaires, seuilCommentaires));

            String vuesRaw = rawRows.get(i).get("vues");
            if (vuesRaw != null && !vuesRaw.isEmpty()) {
                double vues = Double.parseDouble(row.get("vues"));
                row.put("vues_classe", classifierVues(vues, seuilsVues));
            } else {
                row.put("vues_classe", "non_applicable");
            }
        }

        writeCsv(encodedRows, OUTPUT_FILE);
        System.out.println("Fichier encodé sauvegardé : " + OUTPUT_FILE);
        if (!encodedRows.isEmpty()) {
            System.out.println("Colonnes finales : " + encodedRows.get(0).keySet());
        }
    }
}
