package org.example.vinany.weka;

import org.example.vinany.models.DonneesFacebookEncoded;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Affecte les classes aux lignes encodées de la base.
 *
 * <p>Chaque publication est comparée au niveau récent de la page à sa date ({@link NiveauPage}), avec les
 * bornes de {@link BornesDynamiques}. Celles-ci sont apprises sans les derniers mois réservés au test
 * final : ce sont les mêmes règles que dans {@link ModelQuality}, base et modèles restent cohérents.
 *
 * <p>Les noms ne jugent pas la qualité d'un post : ils le situent par rapport à l'habitude du moment.
 */
public final class ClassesFacebook {

    public static final String NON_APPLICABLE = "non_applicable";

    private ClassesFacebook() {
    }

    /**
     * Recalcule les trois classes de toutes les lignes (l'ordre n'a pas d'importance ici).
     *
     * <p>Une mesure absente n'est jamais lue comme 0 : elle n'entre pas dans le calcul des bornes et la
     * ligne reçoit {@value #NON_APPLICABLE}. Il en va de même des premières publications, faute de niveau.
     */
    public static void appliquer(List<DonneesFacebookEncoded> lignes) {
        if (lignes == null || lignes.isEmpty()) return;

        NiveauPage niveau = new NiveauPage(lignes);
        LocalDateTime debutReserve = PartageTemporel.debutReserve(lignes);
        List<NiveauPage.Instantane> instantanes = new ArrayList<>();
        for (DonneesFacebookEncoded e : lignes) instantanes.add(niveau.a(e.getDatePublication()));

        for (String mesure : NiveauPage.MESURES) {
            List<Double> valeurs = new ArrayList<>();
            List<Double> niveaux = new ArrayList<>();
            for (int i = 0; i < lignes.size(); i++) {
                Double v = NiveauPage.mesure(lignes.get(i), mesure);
                double n = instantanes.get(i).reference(mesure);
                if (v == null || Double.isNaN(n) || PartageTemporel.estReservee(lignes.get(i), debutReserve)) continue;
                valeurs.add(v);
                niveaux.add(n);
            }
            BornesDynamiques bornes = valeurs.isEmpty() ? null : BornesDynamiques.apprendre(
                    valeurs.stream().mapToDouble(Double::doubleValue).toArray(),
                    niveaux.stream().mapToDouble(Double::doubleValue).toArray());

            for (int i = 0; i < lignes.size(); i++) {
                affecter(lignes.get(i), mesure, classer(lignes.get(i), mesure, bornes, instantanes.get(i)));
            }
        }
    }

    /** Classe d'une publication avec ces bornes, au niveau de la page à sa date. */
    public static String classer(DonneesFacebookEncoded e, String mesure, BornesDynamiques bornes,
                                 NiveauPage.Instantane instantane) {
        Double v = NiveauPage.mesure(e, mesure);
        double n = instantane.reference(mesure);
        return v == null || bornes == null || Double.isNaN(n) ? NON_APPLICABLE : bornes.classer(v, n);
    }

    private static void affecter(DonneesFacebookEncoded e, String mesure, String classe) {
        switch (mesure) {
            case "reactions" -> e.setReactionsClasse(classe);
            case "commentaires" -> e.setCommentairesClasse(classe);
            default -> e.setVuesClasse(classe);
        }
    }
}
