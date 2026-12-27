package org.example.vinany.services;

import org.example.vinany.dto.SimulationRequest;
import org.example.vinany.models.ModelesClassificationFacebook;
import org.example.vinany.weka.FacebookEncoder;
import org.example.vinany.weka.ModelQuality;
import weka.core.Attribute;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/** Recopie dans les colonnes d'un modèle ce que son binaire contient, pour le présenter sans le relire. */
final class FicheModele {

    private static final String FORMAT = "MODELE_ENTETE_RAPPORT";
    private static final Map<String, String> ALGORITHMES = Map.of(
            "J48 contraint", "J48_CONTRAINT", "Random Forest", "RANDOM_FOREST");
    /** Variables produites par l'encodage d'un brouillon. */
    private static final Set<String> VARIABLES = FacebookEncoder.encodeRow(new SimulationRequest().toRawMap()).keySet();

    private FicheModele() {
    }

    static void remplir(ModelesClassificationFacebook m, ModelQuality.Lot lot) {
        m.setCompatibiliteCode(estUtilisable(lot, m.getVariableCible())
                ? ModelesClassificationFacebook.COMPATIBLE : ModelesClassificationFacebook.INCOMPATIBLE);
        if (lot == null || lot.entete == null || lot.rapport == null) return;
        m.setAlgorithmeCode(ALGORITHMES.get(lot.rapport.modele));
        m.setVerdictCode(lot.rapport.verdict);
        m.setNbPublications(lot.rapport.n);
        m.setSeuils(lot.rapport.tranches);
        m.setRapport(champs(lot.rapport));
        m.setEmpreinteSchema(empreinteSchema(lot));
        m.setFormatModele(FORMAT);
    }

    /**
     * Un modèle sans entête ne dit pas dans quel ordre lire les variables. Une variable que le brouillon
     * ne fournit pas serait lue comme zéro : le modèle est alors écarté.
     */
    static boolean estUtilisable(ModelQuality.Lot lot, String cible) {
        if (lot == null || lot.modele == null || lot.entete == null || lot.entete.classIndex() < 0) return false;
        if (!lot.entete.classAttribute().name().equals(cible) || !lot.entete.classAttribute().isNominal()) return false;
        for (int i = 0; i < lot.entete.numAttributes(); i++) {
            Attribute a = lot.entete.attribute(i);
            if (i == lot.entete.classIndex() || ModelQuality.valeurContexte(lot.entete, a.name()) != null) continue;
            if (!a.isNumeric() || !VARIABLES.contains(a.name())) return false;
        }
        return true;
    }

    private static Map<String, Object> champs(ModelQuality.Rapport rapport) {
        Map<String, Object> champs = new LinkedHashMap<>();
        try {
            for (var champ : ModelQuality.Rapport.class.getFields()) {
                Object valeur = champ.get(rapport);
                champs.put(champ.getName(), valeur instanceof Double d && !Double.isFinite(d) ? null : valeur);
            }
        } catch (IllegalAccessException impossible) {
            throw new IllegalStateException(impossible);
        }
        return champs;
    }

    private static String empreinteSchema(ModelQuality.Lot lot) {
        StringBuilder schema = new StringBuilder();
        for (int i = 0; i < lot.entete.numAttributes(); i++) schema.append(lot.entete.attribute(i)).append('\n');
        return sha256(schema.toString().getBytes(StandardCharsets.UTF_8));
    }

    static String sha256(byte[] octets) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(octets));
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException(impossible);
        }
    }
}
