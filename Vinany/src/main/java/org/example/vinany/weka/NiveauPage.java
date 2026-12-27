package org.example.vinany.weka;

import org.example.vinany.models.DonneesFacebookEncoded;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Niveau récent de la page, tel qu'il était connu à une date donnée.
 *
 * <p>Un seul code sert à l'entraînement et à la prédiction. Pour une publication, on ne regarde que
 * celles parues au moins {@value #AGE_MIN_JOURS} jours plus tôt : leurs mesures étaient déjà stabilisées,
 * et le modèle n'apprend jamais avec une information qu'il n'aurait pas eue.
 *
 * <p>Toutes les valeurs sont des médianes de {@code log(1 + mesure)}, peu sensibles aux publications virales.
 */
public final class NiveauPage {

    /** Fenêtre qui définit le niveau de référence des classes. */
    static final int FENETRE = 30;
    static final int FENETRE_COURTE = 10;
    static final int FENETRE_TYPE = 15;
    static final int AGE_MIN_JOURS = 7;
    /** En dessous, le niveau de référence n'est pas calculé. */
    static final int MIN_MESURES = 5;
    static final int MIN_MESURES_VARIABLE = 3;
    /** Au-delà, le niveau récent décrit mal la page : l'utilisateur est averti. */
    static final int AGE_MAX_JOURS = 30;

    /**
     * Meta a changé la mesure des vues fin 2024. Avant cette date, beaucoup de publications ont moins de
     * vues que de réactions : ces vues restent en base mais ne servent ni au niveau ni à l'apprentissage.
     */
    static final LocalDate VUES_COMPARABLES_DEPUIS = LocalDate.of(2025, 1, 1);

    public static final String PREFIXE = "niveau_";
    static final List<String> MESURES = List.of("reactions", "commentaires", "vues");

    private final List<DonneesFacebookEncoded> publications;

    public NiveauPage(Collection<DonneesFacebookEncoded> lignes) {
        publications = lignes.stream()
                .filter(e -> e.getDatePublication() != null)
                .sorted(Comparator.comparing(DonneesFacebookEncoded::getDatePublication))
                .toList();
    }

    /** Colonnes de contexte, dans l'ordre du CSV d'entraînement. */
    public static List<String> colonnes() {
        List<String> colonnes = new ArrayList<>();
        for (String mesure : MESURES) {
            colonnes.add(PREFIXE + mesure + "_court");
            colonnes.add(PREFIXE + mesure + "_recent");
            colonnes.add(PREFIXE + mesure + "_type");
        }
        return colonnes;
    }

    /** Mesure utilisable pour l'apprentissage, ou {@code null} si elle est absente ou non comparable. */
    public static Double mesure(DonneesFacebookEncoded e, String mesure) {
        return switch (mesure) {
            case "reactions" -> e.getReactions();
            case "commentaires" -> e.getCommentaires();
            case "vues" -> e.getDatePublication() != null
                    && e.getDatePublication().toLocalDate().isBefore(VUES_COMPARABLES_DEPUIS) ? null : e.getVues();
            default -> throw new IllegalArgumentException("Mesure inconnue : " + mesure);
        };
    }

    public static String type(DonneesFacebookEncoded e) {
        if (estVrai(e.getTypePostPhoto())) return "photo";
        if (estVrai(e.getTypePostVideo())) return "video";
        return "autre";
    }

    private static boolean estVrai(Double v) {
        return v != null && v == 1.0;
    }

    /** Niveau connu à cette date (UTC, comme {@code date_publication}). */
    public Instantane a(LocalDateTime date) {
        if (date == null) return new Instantane(List.of(), null);
        LocalDateTime limite = date.minusDays(AGE_MIN_JOURS);
        int fin = 0;
        int haut = publications.size();
        while (fin < haut) {
            int milieu = (fin + haut) >>> 1;
            if (publications.get(milieu).getDatePublication().isAfter(limite)) haut = milieu;
            else fin = milieu + 1;
        }
        return new Instantane(publications.subList(0, fin), date);
    }

    /** Photographie du niveau de la page à une date. */
    public static final class Instantane {
        private final List<DonneesFacebookEncoded> connues;
        private final LocalDateTime date;
        private final Map<String, Double> cache = new LinkedHashMap<>();

        private Instantane(List<DonneesFacebookEncoded> connues, LocalDateTime date) {
            this.connues = connues;
            this.date = date;
        }

        /** Niveau de référence d'une cible ({@code reactions_classe}...), NaN si trop peu de mesures. */
        public double reference(String cible) {
            String mesure = cible.replace("_classe", "");
            return recent(mesure);
        }

        private double recent(String mesure) {
            return cache.computeIfAbsent(PREFIXE + mesure + "_recent",
                    k -> mediane(derniers(mesure, FENETRE, null), MIN_MESURES));
        }

        /** Variables de contexte pour ce type de publication. NaN quand la page n'a pas assez de mesures. */
        public Map<String, Double> variables(String typePost) {
            String type = "photo".equals(typePost) || "video".equals(typePost) ? typePost : "autre";
            Map<String, Double> variables = new LinkedHashMap<>();
            for (String mesure : MESURES) {
                String base = PREFIXE + mesure;
                variables.put(base + "_court", cache.computeIfAbsent(base + "_court",
                        k -> mediane(derniers(mesure, FENETRE_COURTE, null), MIN_MESURES_VARIABLE)));
                double recent = recent(mesure);
                variables.put(base + "_recent", recent);
                double duType = cache.computeIfAbsent(base + "_type_" + type,
                        k -> mediane(derniers(mesure, FENETRE_TYPE, type), MIN_MESURES_VARIABLE));
                variables.put(base + "_type", Double.isNaN(duType) ? recent : duType);
            }
            return variables;
        }

        /** Ajoute les variables de contexte à un brouillon encodé. Une valeur inconnue reste absente. */
        public Map<String, String> completer(Map<String, String> encode, String typePost) {
            Map<String, String> complet = new LinkedHashMap<>(encode);
            variables(typePost).forEach((nom, v) -> complet.put(nom, Double.isNaN(v) ? "" : String.valueOf(v)));
            return complet;
        }

        /** Avertissement si la dernière publication connue est trop ancienne, sinon {@code null}. */
        public String avertissement() {
            if (date == null || connues.isEmpty()) {
                return "Aucune publication assez ancienne en base : le niveau récent de la page est inconnu.";
            }
            long age = ChronoUnit.DAYS.between(connues.get(connues.size() - 1).getDatePublication(), date);
            return age <= AGE_MAX_JOURS ? null
                    : "La dernière publication prise en compte date de " + age
                    + " jours. Relancer une collecte pour actualiser le niveau récent de la page.";
        }

        private List<Double> derniers(String mesure, int nombre, String type) {
            // La fenêtre compte les publications, mesurées ou non, sauf pour le type où on ne garde que lui.
            List<Double> valeurs = new ArrayList<>();
            int lues = 0;
            for (int i = connues.size() - 1; i >= 0 && lues < nombre; i--) {
                DonneesFacebookEncoded e = connues.get(i);
                if (type != null && !type.equals(type(e))) continue;
                lues++;
                Double v = mesure(e, mesure);
                if (v != null) valeurs.add(Math.log1p(v));
            }
            return valeurs;
        }

        private static double mediane(List<Double> valeurs, int minimum) {
            if (valeurs.size() < minimum) return Double.NaN;
            List<Double> triees = valeurs.stream().sorted().toList();
            int n = triees.size();
            return n % 2 == 1 ? triees.get(n / 2) : (triees.get(n / 2 - 1) + triees.get(n / 2)) / 2;
        }
    }
}
