package org.example.vinany.weka;

import org.example.vinany.models.DonneesFacebookEncoded;

import java.util.ArrayList;
import java.util.List;

/**
 * Affecte les classes aux lignes encodées de la base.
 *
 * <p>Les classes sont des <b>tranches fixes de valeurs</b>, calculées sur tout l'historique :
 * réactions et commentaires en deux classes (faible / élevé) séparées par la médiane (celle des
 * posts commentés pour les commentaires) ; vues (vidéos et albums) en tranches à 33 % et 66 %. Ce sont les mêmes règles que celles
 * de {@link FacebookEncoder}, utilisées à l'entraînement : base, CSV et modèles restent cohérents.
 *
 * <p>Les noms ne jugent pas la qualité d'un post : ils désignent seulement la tranche
 * (par exemple faible = 0 à 16 réactions). Les tranches exactes sont enregistrées avec chaque modèle.
 */
public final class ClassesFacebook {

    public static final String NON_APPLICABLE = "non_applicable";

    private ClassesFacebook() {
    }

    /**
     * Recalcule les trois classes de toutes les lignes (l'ordre n'a pas d'importance ici).
     *
     * <p>Une mesure absente ({@code null}) n'est jamais lue comme 0 : elle n'entre pas dans le calcul des
     * seuils et la ligne reçoit {@value #NON_APPLICABLE} pour cette classe. L'entraînement écarte ces lignes.
     */
    public static void appliquer(List<DonneesFacebookEncoded> lignes) {
        if (lignes == null || lignes.isEmpty()) return;

        List<Double> reactionsTriees = new ArrayList<>();
        List<Double> commentairesTries = new ArrayList<>();
        List<Double> vuesTriees = new ArrayList<>();
        for (DonneesFacebookEncoded e : lignes) {
            if (e.getReactions() != null) reactionsTriees.add(e.getReactions());
            if (e.getCommentaires() != null) commentairesTries.add(e.getCommentaires());
            if (e.getVues() != null) vuesTriees.add(e.getVues());
        }
        reactionsTriees.sort(Double::compareTo);
        commentairesTries.sort(Double::compareTo);
        vuesTriees.sort(Double::compareTo);

        double seuilReactions = reactionsTriees.isEmpty() ? Double.NaN
                : FacebookEncoder.seuilReactions(reactionsTriees);
        double seuilCommentaires = commentairesTries.isEmpty() ? Double.NaN
                : FacebookEncoder.seuilCommentaires(commentairesTries);
        List<Long> seuilsVues = FacebookEncoder.seuilsVues(vuesTriees);

        for (DonneesFacebookEncoded e : lignes) {
            e.setReactionsClasse(e.getReactions() != null
                    ? FacebookEncoder.classifierReactions(e.getReactions(), seuilReactions)
                    : NON_APPLICABLE);
            e.setCommentairesClasse(e.getCommentaires() != null
                    ? FacebookEncoder.classifierCommentaires(e.getCommentaires(), seuilCommentaires)
                    : NON_APPLICABLE);
            e.setVuesClasse(e.getVues() != null
                    ? FacebookEncoder.classifierVues(e.getVues(), seuilsVues)
                    : NON_APPLICABLE);
        }
    }
}
