package org.example.vinany.weka;

import org.example.vinany.models.DonneesFacebookEncoded;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Commentaires reçus dans les premières heures, seuls et par rapport à l'habitude de la page au même âge.
 *
 * <p>L'habitude est la médiane des {@value NiveauPage#FENETRE} dernières publications parues au moins
 * {@value NiveauPage#AGE_MIN_JOURS} jours plus tôt. Le même code sert à l'entraînement et au suivi.
 */
public final class PremieresHeures {

    /** Âges, en heures, auxquels une estimation est mise à jour. */
    public static final List<Integer> MOMENTS = List.of(3, 24);
    /** Moment des modèles d'avant publication. */
    public static final int AVANT_PUBLICATION = 0;

    private static final String PREFIXE = "premiers_";

    private final List<DonneesFacebookEncoded> publications;
    private final Map<String, Map<Integer, Integer>> commentaires;

    /** @param commentaires par identifiant Facebook, nombre de commentaires reçus à chaque âge (absent = inconnu) */
    public PremieresHeures(Collection<DonneesFacebookEncoded> lignes,
                           Map<String, Map<Integer, Integer>> commentaires) {
        this.publications = lignes.stream().filter(e -> e.getDatePublication() != null)
                .sorted(Comparator.comparing(DonneesFacebookEncoded::getDatePublication)).toList();
        this.commentaires = commentaires;
    }

    static String colonneCommentaires(int moment) {
        return PREFIXE + "commentaires_" + moment + "h";
    }

    static String colonneEcart(int moment) {
        return PREFIXE + "ecart_" + moment + "h";
    }

    public static List<String> colonnes(int moment) {
        return List.of(colonneCommentaires(moment), colonneEcart(moment));
    }

    /** Toutes les colonnes, dans l'ordre du CSV d'entraînement. */
    public static List<String> colonnes() {
        return MOMENTS.stream().flatMap(m -> colonnes(m).stream()).toList();
    }

    private Integer connus(String fbPostId, int moment) {
        return fbPostId == null ? null : commentaires.getOrDefault(fbPostId, Map.of()).get(moment);
    }

    /** Variables d'une publication parue à cette date (UTC). NaN pour une information inconnue. */
    public Map<String, Double> a(LocalDateTime date, int moment, Integer recus) {
        double nombre = recus == null ? Double.NaN : Math.log1p(recus);
        Map<String, Double> variables = new LinkedHashMap<>();
        variables.put(colonneCommentaires(moment), nombre);
        variables.put(colonneEcart(moment), nombre - habitude(date, moment));
        return variables;
    }

    /** Variables d'une publication de l'historique, pour tous les moments. */
    public Map<String, Double> a(DonneesFacebookEncoded e) {
        Map<String, Double> variables = new LinkedHashMap<>();
        for (int moment : MOMENTS) {
            variables.putAll(a(e.getDatePublication(), moment, connus(e.getFbPostId(), moment)));
        }
        return variables;
    }

    private double habitude(LocalDateTime date, int moment) {
        if (date == null) return Double.NaN;
        LocalDateTime limite = date.minusDays(NiveauPage.AGE_MIN_JOURS);
        List<Double> valeurs = new ArrayList<>();
        int lues = 0;
        for (int i = publications.size() - 1; i >= 0 && lues < NiveauPage.FENETRE; i--) {
            DonneesFacebookEncoded e = publications.get(i);
            if (e.getDatePublication().isAfter(limite)) continue;
            lues++;
            Integer recus = connus(e.getFbPostId(), moment);
            if (recus != null) valeurs.add(Math.log1p(recus));
        }
        return NiveauPage.mediane(valeurs, NiveauPage.MIN_MESURES_VARIABLE);
    }
}
