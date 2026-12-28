package org.example.vinany.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;
import java.util.Map;

/**
 * Résultat de recommandation ou de suggestion de publication Facebook.
 */
@Schema(description = "Résultat de recommandation / suggestion de publication Facebook")
public class RecommandationResultat {

    @Schema(description = "Message récapitulatif")
    private String message;

    @Schema(description = "Message d'erreur éventuel")
    private String erreur;

    // ── Analyse support (commun aux deux modes) ──

    @Schema(description = "Mise en garde si le niveau récent de la page est inconnu ou trop ancien (null sinon)")
    private String avertissementNiveau;

    @Schema(description = "Nombre total de publications observées")
    private int totalObservations;

    @Schema(description = "Nombre de publications observées atteignant l'objectif")
    private int correspondances;

    @Schema(description = "Taux global d'atteinte de l'objectif (0-100 %)")
    private double tauxGlobal;

    @Schema(description = "Données insuffisantes pour des recommandations fiables")
    private boolean supportInsuffisant;

    @Schema(description = "Groupes statistiques par type de post, créneau, jour")
    private List<GroupeStat> groupes;

    // ── Mode RECOMMANDER ──

    @Schema(description = "Top profils observés maximisant les classes voulues")
    private List<ProfilRecommande> profilsRecommandes;

    // ── Mode SUGGERER ──

    @Schema(description = "Score conjoint actuel du brouillon (0-100 %)")
    private Double scoreActuel;

    @Schema(description = "Score du meilleur profil de référence (0-100 %)")
    private Double scoreReference;

    @Schema(description = "Probabilités actuelles par cible")
    private Map<String, Double> probasActuelles;

    @Schema(description = "Suggestions d'amélioration triées par gain décroissant")
    private List<SuggestionItem> suggestions;

    @Schema(description = "Score si toutes les suggestions utiles sont appliquées (0-100 %)")
    private Double scoreAmeliore;

    @Schema(description = "Probabilités si toutes les suggestions utiles sont appliquées")
    private Map<String, Double> probasAmeliorees;

    // ── Sous-classes ──

    public static class GroupeStat {
        public String dimension;
        public String valeur;
        public int n;
        public int succes;
        public double taux;
        public double bas;
        public double haut;
        public boolean suffisant;
        public String note; // "au-dessus", "en dessous", "dans la moyenne", "données insuffisantes"
    }

    public static class ProfilRecommande {
        public int rang;
        public double scoreConjoint; // 0-100
        public Map<String, String> profil; // caractéristiques brutes
        public Map<String, Double> confidences; // cible -> probabilité 0-100
    }

    public static class SuggestionItem {
        public String feature;
        public String valeurProposee;
        public String texte;
        public double scoreApres; // 0-100
        public double gain;       // 0-100 (peut être négatif)
        public boolean utile;     // gain > seuil minimum
    }

    // ── Getters / Setters ──

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public String getErreur() { return erreur; }
    public void setErreur(String erreur) { this.erreur = erreur; }

    public int getTotalObservations() { return totalObservations; }
    public void setTotalObservations(int totalObservations) { this.totalObservations = totalObservations; }

    public int getCorrespondances() { return correspondances; }
    public void setCorrespondances(int correspondances) { this.correspondances = correspondances; }

    public double getTauxGlobal() { return tauxGlobal; }
    public void setTauxGlobal(double tauxGlobal) { this.tauxGlobal = tauxGlobal; }

    public boolean isSupportInsuffisant() { return supportInsuffisant; }
    public void setSupportInsuffisant(boolean supportInsuffisant) { this.supportInsuffisant = supportInsuffisant; }

    public List<GroupeStat> getGroupes() { return groupes; }
    public void setGroupes(List<GroupeStat> groupes) { this.groupes = groupes; }

    public List<ProfilRecommande> getProfilsRecommandes() { return profilsRecommandes; }
    public void setProfilsRecommandes(List<ProfilRecommande> profilsRecommandes) { this.profilsRecommandes = profilsRecommandes; }

    public String getAvertissementNiveau() { return avertissementNiveau; }
    public void setAvertissementNiveau(String avertissementNiveau) { this.avertissementNiveau = avertissementNiveau; }

    public Double getScoreActuel() { return scoreActuel; }
    public void setScoreActuel(Double scoreActuel) { this.scoreActuel = scoreActuel; }

    public Double getScoreReference() { return scoreReference; }
    public void setScoreReference(Double scoreReference) { this.scoreReference = scoreReference; }

    public Map<String, Double> getProbasActuelles() { return probasActuelles; }
    public void setProbasActuelles(Map<String, Double> probasActuelles) { this.probasActuelles = probasActuelles; }

    public List<SuggestionItem> getSuggestions() { return suggestions; }
    public void setSuggestions(List<SuggestionItem> suggestions) { this.suggestions = suggestions; }

    public Double getScoreAmeliore() { return scoreAmeliore; }
    public void setScoreAmeliore(Double scoreAmeliore) { this.scoreAmeliore = scoreAmeliore; }

    public Map<String, Double> getProbasAmeliorees() { return probasAmeliorees; }
    public void setProbasAmeliorees(Map<String, Double> probasAmeliorees) { this.probasAmeliorees = probasAmeliorees; }
}
