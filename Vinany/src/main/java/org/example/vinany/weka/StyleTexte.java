package org.example.vinany.weka;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/** Mesures de mise en forme d'un texte. Le même calcul sert à la collecte et à la prédiction. */
public final class StyleTexte {

    private static final Pattern EMOJI = Pattern.compile(
            "[\\x{1F300}-\\x{1FAFF}\\x{2600}-\\x{27BF}\\x{1F1E6}-\\x{1F1FF}]");

    public static final List<String> COLONNES = List.of(
            "nb_emojis", "nb_sauts_ligne", "nb_exclamations", "part_majuscules", "nb_chiffres");

    private StyleTexte() {
    }

    public static int compterEmojis(String texte) {
        return texte == null ? 0 : (int) EMOJI.matcher(texte).results().count();
    }

    /** Une valeur par colonne. Un texte {@code null} est inconnu : aucune valeur n'est rendue. */
    public static Map<String, Double> mesurer(String texte) {
        Map<String, Double> mesures = new LinkedHashMap<>();
        if (texte == null) return mesures;
        long caracteres = texte.codePoints().count();
        mesures.put("nb_emojis", (double) compterEmojis(texte));
        mesures.put("nb_sauts_ligne", (double) texte.chars().filter(c -> c == '\n').count());
        mesures.put("nb_exclamations", (double) texte.chars().filter(c -> c == '!').count());
        mesures.put("part_majuscules", caracteres == 0 ? 0
                : (double) texte.codePoints().filter(Character::isUpperCase).count() / caracteres);
        mesures.put("nb_chiffres", (double) texte.codePoints().filter(Character::isDigit).count());
        return mesures;
    }
}
