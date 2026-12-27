package org.example.vinany.dto;

import java.util.List;

/**
 * Résultat renvoyé au frontend après un lancement d'entraînement Weka.
 */
public class EntrainementResultat {

    /** Résumé textuel global (ex. "3 modèles traités"). */
    private String message;

    /** Erreur globale si le pipeline n'a pas pu démarrer (ex. CSV absent). */
    private String erreur;

    /** Résultat par cible (reactions_classe, commentaires_classe, vues_classe). */
    private List<CibleResultat> cibles;

    public EntrainementResultat() {}

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public String getErreur() { return erreur; }
    public void setErreur(String erreur) { this.erreur = erreur; }

    public List<CibleResultat> getCibles() { return cibles; }
    public void setCibles(List<CibleResultat> cibles) { this.cibles = cibles; }

    // ------------------------------------------------------------------

    public static class CibleResultat {

        /** Nom de la variable cible (ex. "reactions_classe"). */
        private String cible;

        /** Verdict d'évaluation : FIABLE | A_CONFIRMER | NON_FIABLE | INSUFFISANT | ERREUR. */
        private String verdict;

        /** Nom du meilleur candidat sélectionné : "J48 contraint", "Random Forest", "Random Forest régularisé",
         *  "Random Forest très régularisé" ou "aucun". */
        private String modele;

        /** Exactitude en validation dans le temps, 0–100 (null si non calculée). */
        private Double accuracy;

        /** Exactitude du modèle classe majoritaire, 0–100 (null si non calculée). */
        private Double baseline;

        /** Nombre d'instances (publications) utilisées pour cette cible. */
        private Integer nbInstances;

        /** Texte complet du rapport ModelQuality.Rapport.resume(). */
        private String resume;

        /** Vrai si le modèle a été enregistré dans la table modeles_classification_facebook. */
        private boolean stocke;

        /** Valeur de nom_modele telle qu'insérée en base, null si non stocké. */
        private String nomModeleDb;

        /** Ce que contient chaque classe de ce modèle, ex. {faible="0 à 16 réactions", ...}. */
        private java.util.Map<String, String> descriptionsClasses;

        /** Publications des derniers mois, gardées hors de l'entraînement (null sans test final). */
        private Integer nbTestFinal;

        /** Exactitude du modèle sur ces publications, 0 à 100. */
        private Double accuracyTestFinal;

        /** Exactitude de la meilleure règle naïve sur ces publications, 0 à 100. */
        private Double baselineTestFinal;

        /** Marge d'erreur de l'écart entre ces deux exactitudes, en points. */
        private Double margeTestFinal;

        public CibleResultat() {}

        public Double getMargeTestFinal() { return margeTestFinal; }
        public void setMargeTestFinal(Double margeTestFinal) { this.margeTestFinal = margeTestFinal; }

        public Integer getNbTestFinal() { return nbTestFinal; }
        public void setNbTestFinal(Integer nbTestFinal) { this.nbTestFinal = nbTestFinal; }

        public Double getAccuracyTestFinal() { return accuracyTestFinal; }
        public void setAccuracyTestFinal(Double accuracyTestFinal) { this.accuracyTestFinal = accuracyTestFinal; }

        public Double getBaselineTestFinal() { return baselineTestFinal; }
        public void setBaselineTestFinal(Double baselineTestFinal) { this.baselineTestFinal = baselineTestFinal; }

        public String getCible() { return cible; }
        public void setCible(String cible) { this.cible = cible; }

        public String getVerdict() { return verdict; }
        public void setVerdict(String verdict) { this.verdict = verdict; }

        public String getModele() { return modele; }
        public void setModele(String modele) { this.modele = modele; }

        public Double getAccuracy() { return accuracy; }
        public void setAccuracy(Double accuracy) { this.accuracy = accuracy; }

        public Double getBaseline() { return baseline; }
        public void setBaseline(Double baseline) { this.baseline = baseline; }

        public Integer getNbInstances() { return nbInstances; }
        public void setNbInstances(Integer nbInstances) { this.nbInstances = nbInstances; }

        public String getResume() { return resume; }
        public void setResume(String resume) { this.resume = resume; }

        public boolean isStocke() { return stocke; }
        public void setStocke(boolean stocke) { this.stocke = stocke; }

        public java.util.Map<String, String> getDescriptionsClasses() { return descriptionsClasses; }
        public void setDescriptionsClasses(java.util.Map<String, String> descriptionsClasses) {
            this.descriptionsClasses = descriptionsClasses;
        }

        public String getNomModeleDb() { return nomModeleDb; }
        public void setNomModeleDb(String nomModeleDb) { this.nomModeleDb = nomModeleDb; }
    }
}
