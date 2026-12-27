package org.example.vinany.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Objet de transfert décrivant l'état et la progression en temps réel
 * d'une opération de collecte Facebook.
 */
@Schema(description = "État et progression en temps réel de la collecte")
public class CollecteProgression {

    @Schema(description = "Tâche décrite, absente si la page n'a jamais été collectée")
    private java.util.UUID executionId;

    @Schema(description = "Indique si une collecte est actuellement en cours", example = "true")
    private boolean enCours;

    @Schema(description = "Nombre total de publications à traiter", example = "100")
    private int total;

    @Schema(description = "Nombre de publications déjà traitées", example = "24")
    private int actuel;

    @Schema(description = "Pourcentage d'avancement de 0.0 à 100.0", example = "24.0")
    private double pourcentage;

    @Schema(description = "Étape courante du processus", example = "TRAITEMENT_POSTS")
    private String etape;

    @Schema(description = "Message détaillé pour l'affichage", example = "Traitement de la publication 24/100...")
    private String message;

    @Schema(description = "Date de début demandée", example = "2024-01-01")
    private String since;

    @Schema(description = "Date de fin demandée", example = "2024-12-31")
    private String until;

    @Schema(description = "Résultat final une fois la collecte terminée avec succès")
    private CollecteResultat resultat;

    @Schema(description = "Message d'erreur si la collecte a échoué")
    private String erreur;

    @Schema(description = "Horodatage de début (millisecondes)")
    private long debutTimestamp;

    @Schema(description = "Horodatage de fin (millisecondes)")
    private long finTimestamp;

    public CollecteProgression() {
        this.enCours = false;
        this.total = 0;
        this.actuel = 0;
        this.pourcentage = 0.0;
        this.etape = "EN_ATTENTE";
        this.message = "Prêt à démarrer la collecte";
    }

    public java.util.UUID getExecutionId() {
        return executionId;
    }

    public void setExecutionId(java.util.UUID executionId) {
        this.executionId = executionId;
    }

    public boolean isEnCours() {
        return enCours;
    }

    public void setEnCours(boolean enCours) {
        this.enCours = enCours;
    }

    public int getTotal() {
        return total;
    }

    public void setTotal(int total) {
        this.total = total;
    }

    public int getActuel() {
        return actuel;
    }

    public void setActuel(int actuel) {
        this.actuel = actuel;
    }

    public double getPourcentage() {
        return pourcentage;
    }

    public void setPourcentage(double pourcentage) {
        this.pourcentage = pourcentage;
    }

    public String getEtape() {
        return etape;
    }

    public void setEtape(String etape) {
        this.etape = etape;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getSince() {
        return since;
    }

    public void setSince(String since) {
        this.since = since;
    }

    public String getUntil() {
        return until;
    }

    public void setUntil(String until) {
        this.until = until;
    }

    public CollecteResultat getResultat() {
        return resultat;
    }

    public void setResultat(CollecteResultat resultat) {
        this.resultat = resultat;
    }

    public String getErreur() {
        return erreur;
    }

    public void setErreur(String erreur) {
        this.erreur = erreur;
    }

    public long getDebutTimestamp() {
        return debutTimestamp;
    }

    public void setDebutTimestamp(long debutTimestamp) {
        this.debutTimestamp = debutTimestamp;
    }

    public long getFinTimestamp() {
        return finTimestamp;
    }

    public void setFinTimestamp(long finTimestamp) {
        this.finTimestamp = finTimestamp;
    }
}

