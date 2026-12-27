package org.example.vinany.weka;

import org.example.vinany.models.DonneesFacebookEncoded;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Résultat passé des publications au texte le plus ressemblant.
 *
 * <p>Les textes sont comparés par leurs groupes de 3 à 5 lettres, ce qui marche en malgache comme en
 * français et supporte les fautes. Pour les {@value #VOISINS} textes les plus proches, on moyenne l'écart
 * au niveau de la page : « ce genre de texte fait d'habitude mieux, ou moins bien, que le reste ».
 *
 * <p>Comme pour {@link NiveauPage}, seules comptent les publications parues au moins
 * {@value NiveauPage#AGE_MIN_JOURS} jours plus tôt. Le même code sert à l'entraînement et à la prédiction.
 */
public final class TextesProches {

    static final int VOISINS = 10;
    /** En dessous, les voisins ne seraient pas assez ressemblants pour être utiles. */
    static final int MIN_PUBLICATIONS = 20;
    private static final int GROUPE_MIN = 3;
    private static final int GROUPE_MAX = 5;

    public static final String PREFIXE = "proches_";
    /** Tout espace Unicode, insécable compris. */
    private static final Pattern ESPACES = Pattern.compile("[\\p{Z}\\s]+");

    private record Texte(int[] groupes, double[] poids) {
    }

    private final Map<String, Integer> vocabulaire = new HashMap<>();
    private final List<DonneesFacebookEncoded> publications;
    private final List<Texte> textes = new ArrayList<>();
    /** Par mesure : écart au niveau de la page à la date de chaque publication, NaN s'il est inconnu. */
    private final Map<String, double[]> ecarts = new LinkedHashMap<>();

    /** @param messages texte de chaque publication, par identifiant Facebook (absent = texte inconnu) */
    public TextesProches(Collection<DonneesFacebookEncoded> lignes, Map<String, String> messages, NiveauPage niveau) {
        publications = lignes.stream().filter(e -> e.getDatePublication() != null)
                .sorted(Comparator.comparing(DonneesFacebookEncoded::getDatePublication)).toList();
        for (String mesure : NiveauPage.MESURES) ecarts.put(mesure, new double[publications.size()]);
        for (int i = 0; i < publications.size(); i++) {
            DonneesFacebookEncoded e = publications.get(i);
            textes.add(vectoriser(e.getFbPostId() == null ? null : messages.get(e.getFbPostId()), true));
            NiveauPage.Instantane alors = niveau.a(e.getDatePublication());
            for (String mesure : NiveauPage.MESURES) {
                Double v = NiveauPage.mesure(e, mesure);
                ecarts.get(mesure)[i] = v == null ? Double.NaN : Math.log1p(v) - alors.reference(mesure);
            }
        }
    }

    public static List<String> colonnes() {
        List<String> colonnes = new ArrayList<>();
        for (String mesure : NiveauPage.MESURES) colonnes.add(PREFIXE + mesure);
        colonnes.add(PREFIXE + "similarite");
        return colonnes;
    }

    /** Variables d'un texte publié à cette date (UTC). NaN quand le texte est vide ou l'historique trop court. */
    public Map<String, Double> a(LocalDateTime date, String message) {
        Map<String, Double> variables = new LinkedHashMap<>();
        for (String colonne : colonnes()) variables.put(colonne, Double.NaN);
        if (date == null || message == null) return variables;

        Texte texte = vectoriser(message, false);
        double[] poids = new double[vocabulaire.size()];
        for (int k = 0; k < texte.groupes.length; k++) poids[texte.groupes[k]] = texte.poids[k];

        LocalDateTime limite = date.minusDays(NiveauPage.AGE_MIN_JOURS);
        int fin = 0;
        while (fin < publications.size() && !publications.get(fin).getDatePublication().isAfter(limite)) fin++;
        double[] similarites = new double[fin];
        double max = 0;
        for (int i = 0; i < fin; i++) {
            Texte autre = textes.get(i);
            double s = 0;
            for (int k = 0; k < autre.groupes.length; k++) s += poids[autre.groupes[k]] * autre.poids[k];
            similarites[i] = s;
            max = Math.max(max, s);
        }
        variables.put(PREFIXE + "similarite", max);
        if (message.isEmpty()) return variables;
        for (String mesure : NiveauPage.MESURES) {
            variables.put(PREFIXE + mesure, moyenneDesVoisins(similarites, ecarts.get(mesure)));
        }
        return variables;
    }

    /** Les mêmes variables pour un brouillon, prêtes à encoder : une valeur inconnue reste vide. */
    public Map<String, String> variables(LocalDateTime date, String message) {
        Map<String, String> variables = new LinkedHashMap<>();
        a(date, message).forEach((k, v) -> variables.put(k, v.isNaN() ? "" : String.valueOf(v)));
        return variables;
    }

    private static double moyenneDesVoisins(double[] similarites, double[] ecarts) {
        List<Integer> connues = new ArrayList<>();
        for (int i = 0; i < similarites.length; i++) if (!Double.isNaN(ecarts[i])) connues.add(i);
        if (connues.size() < MIN_PUBLICATIONS) return Double.NaN;
        connues.sort(Comparator.comparingDouble((Integer i) -> -similarites[i]));
        double somme = 0;
        double total = 0;
        for (int i : connues.subList(0, VOISINS)) {
            double poids = similarites[i] + 1e-6;
            somme += poids * ecarts[i];
            total += poids;
        }
        return somme / total;
    }

    /** Groupes de lettres pondérés par 1 + log(fréquence), en vecteur de longueur 1. */
    private Texte vectoriser(String message, boolean enrichir) {
        Map<String, Integer> frequences = new HashMap<>();
        if (message != null) {
            for (String mot : ESPACES.split(message.toLowerCase(Locale.ROOT))) {
                if (!mot.isEmpty()) compterGroupes((" " + mot + " ").codePoints().toArray(), frequences);
            }
        }
        int[] groupes = new int[frequences.size()];
        double[] poids = new double[frequences.size()];
        double norme = 0;
        int n = 0;
        for (Map.Entry<String, Integer> f : frequences.entrySet()) {
            double p = 1 + Math.log(f.getValue());
            norme += p * p;
            Integer id = enrichir ? vocabulaire.computeIfAbsent(f.getKey(), k -> vocabulaire.size())
                    : vocabulaire.get(f.getKey());
            if (id == null) continue; // groupe jamais vu : il ne ressemble à aucun texte passé
            groupes[n] = id;
            poids[n++] = p;
        }
        for (int i = 0; i < n; i++) poids[i] /= Math.sqrt(norme);
        return new Texte(Arrays.copyOf(groupes, n), Arrays.copyOf(poids, n));
    }

    /** En caractères Unicode entiers : un emoji ou une lettre stylisée compte pour un seul signe. */
    private static void compterGroupes(int[] mot, Map<String, Integer> frequences) {
        for (int taille = GROUPE_MIN; taille <= GROUPE_MAX; taille++) {
            if (mot.length <= taille) { // mot court : compté une seule fois en entier
                frequences.merge(new String(mot, 0, mot.length), 1, Integer::sum);
                return;
            }
            for (int debut = 0; debut + taille <= mot.length; debut++) {
                frequences.merge(new String(mot, debut, taille), 1, Integer::sum);
            }
        }
    }
}
