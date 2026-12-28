package org.example.vinany.weka;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Bornes des classes faible / moyen / élevé, relatives au niveau récent de la page.
 *
 * <p>On apprend les tiers des écarts {@code log(1 + valeur) - niveau}, où le niveau vient de
 * {@link NiveauPage}. Pour un niveau donné, ces écarts redonnent des bornes entières : « élevé » veut
 * dire « nettement plus que d'habitude en ce moment », que la page soit dans un mois fort ou faible.
 *
 * <p>Si les données ne permettent pas trois groupes assez remplis, on se replie sur deux groupes.
 */
public final class BornesDynamiques implements Serializable {

    private static final long serialVersionUID = 1L;

    /** Part minimale des publications d'apprentissage dans chaque classe. */
    static final double PART_MIN_CLASSE = 0.15;

    private static final double EPS = 1e-9;

    /** Écarts au niveau, croissants : deux pour trois classes, un pour deux classes. */
    private final double[] ecarts;

    BornesDynamiques(double... ecarts) {
        this.ecarts = ecarts.clone();
    }

    /** Apprend les bornes sur les seules publications fournies (jamais sur celles du test). */
    public static BornesDynamiques apprendre(double[] valeurs, double[] niveaux) {
        if (valeurs.length == 0 || valeurs.length != niveaux.length) {
            throw new IllegalArgumentException("Aucune valeur pour apprendre les bornes.");
        }
        double[] ecarts = new double[valeurs.length];
        for (int i = 0; i < ecarts.length; i++) ecarts[i] = Math.log1p(valeurs[i]) - niveaux[i];
        Arrays.sort(ecarts);

        BornesDynamiques trois = new BornesDynamiques(quantile(ecarts, 1.0 / 3), quantile(ecarts, 2.0 / 3));
        return trois.classesAssezRemplies(valeurs, niveaux) ? trois : new BornesDynamiques(quantile(ecarts, 0.5));
    }

    private static double quantile(double[] triees, double p) {
        return triees[(int) Math.floor(p * (triees.length - 1))];
    }

    private boolean classesAssezRemplies(double[] valeurs, double[] niveaux) {
        int[] effectifs = new int[ecarts.length + 1];
        for (int i = 0; i < valeurs.length; i++) effectifs[rang(valeurs[i], niveaux[i])]++;
        return Arrays.stream(effectifs).allMatch(e -> e >= PART_MIN_CLASSE * valeurs.length);
    }

    /**
     * Bornes hautes incluses de chaque classe sauf la dernière, pour un niveau donné. Elles sont entières
     * et strictement croissantes : chaque classe garde au moins une valeur possible.
     */
    public long[] bornes(double niveau) {
        long[] bornes = new long[ecarts.length];
        long precedente = -1;
        for (int i = 0; i < bornes.length; i++) {
            long borne = (long) Math.floor(Math.expm1(niveau + ecarts[i]) + EPS);
            bornes[i] = Math.max(precedente + 1, borne);
            precedente = bornes[i];
        }
        return bornes;
    }

    private int rang(double valeur, double niveau) {
        long[] bornes = bornes(niveau);
        int i = 0;
        while (i < bornes.length && valeur > bornes[i]) i++;
        return i;
    }

    /** Noms des classes, du plus bas au plus haut. */
    public List<String> classes() {
        return ecarts.length == 2
                ? List.of(FacebookEncoder.FAIBLE, FacebookEncoder.MOYEN, FacebookEncoder.ELEVE)
                : List.of(FacebookEncoder.FAIBLE, FacebookEncoder.ELEVE);
    }

    public String classer(double valeur, double niveau) {
        return classes().get(rang(valeur, niveau));
    }

    /** Tranche de chaque classe pour ce niveau, ex. {faible="0-52", moyen="53-168", eleve="169+"}. */
    public Map<String, String> tranches(double niveau) {
        long[] bornes = bornes(niveau);
        List<String> noms = new ArrayList<>(classes());
        Map<String, String> tranches = new LinkedHashMap<>();
        long min = 0;
        for (int i = 0; i < noms.size(); i++) {
            if (i == bornes.length) {
                tranches.put(noms.get(i), min + "+");
            } else {
                tranches.put(noms.get(i), min == bornes[i] ? String.valueOf(min) : min + "-" + bornes[i]);
                min = bornes[i] + 1;
            }
        }
        return tranches;
    }
}
