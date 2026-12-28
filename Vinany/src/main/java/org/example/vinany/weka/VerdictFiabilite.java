package org.example.vinany.weka;

import java.util.List;

/**
 * Règles du verdict de fiabilité, volontairement sans dépendance à Weka pour pouvoir être testées seules.
 *
 * <p>Un modèle n'est FIABLE que si deux conditions sont réunies :
 * <ol>
 *   <li><b>marge</b> : sa précision dans le temps, diminuée de {@value #Z} erreurs standard (borne basse d'un
 *       intervalle unilatéral à 95 %), dépasse encore la meilleure règle naïve de {@value #MIN_LIFT} ;</li>
 *   <li><b>constance</b> : il bat cette règle dans au moins la moitié des blocs de test où elle ne réussit pas
 *       déjà parfaitement (on ne peut pas faire mieux que 100 %), et il gagne plus de blocs qu'il n'en perd.
 *       Les défaites comptent dans <b>tous</b> les blocs, y compris ceux où la référence est parfaite : faire moins
 *       bien qu'une règle naïve parfaite est une défaite. Un cumul flatteur dû à un ou deux blocs ne suffit pas.</li>
 * </ol>
 *
 * <p>Le test final tranche ensuite : il confirme (FIABLE), il contredit (NON_FIABLE), ou l'écart reste dans sa
 * marge d'erreur, faute d'assez de posts récents (A_CONFIRMER).
 */
final class VerdictFiabilite {

    /** Quantile unilatéral à 95 % : la vraie précision dépasse la référence avec 95 % de confiance. */
    static final double Z = 1.645;
    /** Gain minimal, après marge d'erreur, sur la meilleure référence. */
    static final double MIN_LIFT = 0.03;
    /** Écart entre validation aléatoire et dans le temps au-delà duquel on avertit, dans les deux sens. */
    static final double ECART_ALERTE = 0.10;

    private static final double EPS = 1e-9;

    private VerdictFiabilite() {
    }

    /** Résultat d'un bloc de test : exactitude du modèle et des deux règles naïves (0..1). */
    record Bloc(double modele, double referenceMajoritaire, double referenceRecente) {
    }

    /**
     * Bilan bloc par bloc. {@code informatifs} et {@code gagnes} ignorent les blocs où la référence est déjà
     * parfaite (aucune victoire possible) ; {@code perdus} compte tous les blocs.
     */
    record Constance(int informatifs, int gagnes, int perdus) {
        boolean suffisante() {
            if (informatifs < 2) return true; // trop peu de blocs informatifs pour juger la constance
            return gagnes >= (informatifs + 1) / 2 && gagnes > perdus;
        }
    }

    static Constance constance(List<Bloc> blocs, boolean referenceMajoritaire) {
        int informatifs = 0;
        int gagnes = 0;
        int perdus = 0;
        for (Bloc b : blocs) {
            double base = referenceMajoritaire ? b.referenceMajoritaire() : b.referenceRecente();
            if (b.modele() < base - EPS) perdus++;
            if (base >= 1.0 - EPS) continue; // aucune victoire possible sur ce bloc
            informatifs++;
            if (b.modele() > base + EPS) gagnes++;
        }
        return new Constance(informatifs, gagnes, perdus);
    }

    static boolean margeSuffisante(double accuracy, double erreurStandard, double baseline) {
        return accuracy - Z * erreurStandard > baseline + MIN_LIFT;
    }

    /**
     * Marge d'erreur à 95 % de l'écart entre un modèle et une règle naïve mesurés sur les mêmes posts. Seuls
     * comptent les posts où un seul des deux a raison.
     *
     * @param gagnes posts où le modèle a raison et la règle a tort
     * @param perdus posts où le modèle a tort et la règle a raison
     */
    static double margeEcart(int gagnes, int perdus, int total) {
        if (total == 0) return Double.NaN;
        double ecart = gagnes - perdus;
        return Z * Math.sqrt(gagnes + perdus - ecart * ecart / total) / total;
    }

    /** Ce que le test final permet de dire de l'écart avec la référence. */
    enum TestFinal { CONFIRME, INCERTAIN, CONTREDIT }

    static TestFinal testFinal(int nbTests, double ecart, double marge) {
        if (nbTests == 0) return TestFinal.INCERTAIN;
        if (ecart - marge > EPS) return TestFinal.CONFIRME;
        return ecart + marge < -EPS ? TestFinal.CONTREDIT : TestFinal.INCERTAIN;
    }

    /** Message d'alerte si les deux validations divergent de plus de {@value #ECART_ALERTE}, sinon {@code null}. */
    static String alerteEcart(double accuracy, double accuracyAleatoire) {
        double ecart = accuracyAleatoire - accuracy;
        if (ecart > ECART_ALERTE) {
            return " [!] gros écart avec la validation dans le temps : le modèle dépend de l'époque des posts";
        }
        if (ecart < -ECART_ALERTE) {
            return " [!] la validation dans le temps est bien meilleure que l'aléatoire : les derniers posts sont "
                    + "peut-être plus réguliers, à confirmer sur de nouveaux posts";
        }
        return null;
    }
}
