package org.example.vinany.weka;

import org.example.vinany.models.DonneesFacebookEncoded;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Sépare les publications les plus récentes, réservées au test final.
 *
 * <p>Le modèle est choisi et entraîné sur ce qui précède. Il est ensuite mesuré une seule fois sur ces
 * derniers mois, comme il le serait sur de vraies nouvelles publications.
 */
public final class PartageTemporel {

    static final int MOIS_RESERVES = 3;
    /** Une petite page garde l'essentiel de ses publications pour apprendre. */
    static final double PART_MAX = 0.20;
    /** En dessous, un test final n'apprendrait rien : tout sert à l'entraînement. */
    static final int MIN_RESERVE = 20;

    private PartageTemporel() {
    }

    /** Date de la première publication réservée, ou {@code null} s'il n'y en a pas assez. */
    public static LocalDateTime debutReserve(List<DonneesFacebookEncoded> lignes) {
        List<LocalDateTime> dates = lignes.stream().map(DonneesFacebookEncoded::getDatePublication)
                .filter(java.util.Objects::nonNull).sorted().toList();
        if (dates.isEmpty()) return null;
        LocalDateTime debut = dates.get(dates.size() - 1).minusMonths(MOIS_RESERVES);
        int nombre = (int) dates.stream().filter(d -> !d.isBefore(debut)).count();
        nombre = Math.min(nombre, (int) Math.floor(PART_MAX * dates.size()));
        return nombre < MIN_RESERVE ? null : dates.get(dates.size() - nombre);
    }

    public static boolean estReservee(DonneesFacebookEncoded e, LocalDateTime debutReserve) {
        return debutReserve != null && e.getDatePublication() != null
                && !e.getDatePublication().isBefore(debutReserve);
    }
}
