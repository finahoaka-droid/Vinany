package org.example.vinany.weka;

import java.util.*;

/**
 * Analyse empirique des données observées pour une combinaison de classes cibles.
 * Compte le taux de succès par groupe (type de post, créneau horaire, jour)
 * avec intervalle de Wilson à 95 %.
 * Aucun modèle Weka utilisé ici : uniquement les données encodées stockées en base.
 */
public class FacebookSupportAnalysis {

    public static final int MIN_CORRESPONDANCES = 5;
    public static final int MIN_GROUPE = 10;
    static final double Z = 1.96;

    public static class Groupe {
        public String dimension;
        public String valeur;
        public int n;
        public int succes;
        public double taux;
        public double bas;
        public double haut;

        public boolean suffisant() {
            return n >= MIN_GROUPE;
        }
    }

    public static class Resultat {
        public int total;
        public int correspondances;
        public double tauxGlobal;
        public List<Groupe> groupes = new ArrayList<>();

        public boolean suffisant() {
            return correspondances >= MIN_CORRESPONDANCES;
        }
    }

    /** Intervalle de Wilson à 95 % : {bas, haut}. */
    static double[] wilson(int k, int n) {
        if (n == 0) return new double[]{0, 1};
        double p = (double) k / n;
        double z2 = Z * Z;
        double denominateur = 1 + z2 / n;
        double centre = (p + z2 / (2.0 * n)) / denominateur;
        double marge = Z * Math.sqrt(p * (1 - p) / n + z2 / (4.0 * n * n)) / denominateur;
        return new double[]{Math.max(0, centre - marge), Math.min(1, centre + marge)};
    }

    static String creneau(String heure) {
        int h;
        try { h = Integer.parseInt(heure.trim()); } catch (Exception e) { return "inconnu"; }
        if (h >= 5 && h < 11) return "matin (5h-11h)";
        if (h >= 11 && h < 14) return "midi (11h-14h)";
        if (h >= 14 && h < 18) return "après-midi (14h-18h)";
        if (h >= 18 && h < 23) return "soir (18h-23h)";
        return "nuit (23h-5h)";
    }

    /**
     * Analyse les lignes brutes et encodées (issues de la base) pour les cibles demandées.
     * @param bruts   liste de Map {type_post, jour_semaine, heure_publication, ...}
     * @param encodes classes des mêmes publications, dans le même ordre (l'appelant rapproche les deux
     *                tables par {@code fb_post_id})
     * @param cibles  cible -> classe voulue, ex: {"reactions_classe":"fort"}
     */
    public static Resultat analyser(List<Map<String, String>> bruts,
                                     List<Map<String, String>> encodes,
                                     Map<String, String> cibles) {
        if (bruts.size() != encodes.size()) {
            throw new IllegalArgumentException("Publications brutes et classes non rapprochées.");
        }
        int n = bruts.size();
        Resultat resultat = new Resultat();
        resultat.total = n;

        Map<String, int[]> compteurs = new LinkedHashMap<>();
        for (int i = 0; i < n; i++) {
            boolean atteint = true;
            for (Map.Entry<String, String> cible : cibles.entrySet()) {
                if (!cible.getValue().equals(encodes.get(i).get(cible.getKey()))) atteint = false;
            }
            if (atteint) resultat.correspondances++;

            Map<String, String> ligne = bruts.get(i);
            String[][] dimensions = {
                    {"type de post", ligne.getOrDefault("type_post", "")},
                    {"créneau horaire", creneau(ligne.getOrDefault("heure_publication", ""))},
                    {"jour", ligne.getOrDefault("jour_semaine", "")}
            };
            for (String[] dimension : dimensions) {
                int[] c = compteurs.computeIfAbsent(dimension[0] + "\u001f" + dimension[1], k -> new int[2]);
                c[0]++;
                if (atteint) c[1]++;
            }
        }
        resultat.tauxGlobal = n == 0 ? 0 : (double) resultat.correspondances / n;

        for (Map.Entry<String, int[]> entree : compteurs.entrySet()) {
            String[] cle = entree.getKey().split("\u001f", -1);
            Groupe g = new Groupe();
            g.dimension = cle[0];
            g.valeur = cle[1];
            g.n = entree.getValue()[0];
            g.succes = entree.getValue()[1];
            g.taux = g.n > 0 ? (double) g.succes / g.n : 0;
            double[] ic = wilson(g.succes, g.n);
            g.bas = ic[0];
            g.haut = ic[1];
            resultat.groupes.add(g);
        }
        resultat.groupes.sort(Comparator.comparing((Groupe g) -> g.dimension)
                .thenComparing((Groupe g) -> -g.bas));
        return resultat;
    }
}
