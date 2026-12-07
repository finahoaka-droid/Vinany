package org.example.vinany.dto;

/**
 * Résultat renvoyé au frontend après une collecte.
 */
public class CollecteResultat {

    private int nbPublicationsCollectees;
    private int nbLignesBrutes;
    private int nbLignesEncoded;
    private String cheminCsvTrace;
    private String cheminCsvTraceEncoded;
    private String since;
    private String until;
    private String message;
    private String erreurApi;
    private int nbLignesCreees;
    private int nbLignesMisesAJour;
    private int nbPublicationsIgnorees;
    private java.util.List<String> avertissements = new java.util.ArrayList<>();

    public CollecteResultat() {}

    public int getNbLignesCreees() { return nbLignesCreees; }
    public void setNbLignesCreees(int nbLignesCreees) { this.nbLignesCreees = nbLignesCreees; }

    public int getNbLignesMisesAJour() { return nbLignesMisesAJour; }
    public void setNbLignesMisesAJour(int nbLignesMisesAJour) { this.nbLignesMisesAJour = nbLignesMisesAJour; }

    public int getNbPublicationsIgnorees() { return nbPublicationsIgnorees; }
    public void setNbPublicationsIgnorees(int nbPublicationsIgnorees) { this.nbPublicationsIgnorees = nbPublicationsIgnorees; }

    public java.util.List<String> getAvertissements() { return avertissements; }
    public void setAvertissements(java.util.List<String> avertissements) { this.avertissements = avertissements; }

    public int getNbPublicationsCollectees() { return nbPublicationsCollectees; }
    public void setNbPublicationsCollectees(int nbPublicationsCollectees) {
        this.nbPublicationsCollectees = nbPublicationsCollectees;
    }

    public int getNbLignesBrutes() { return nbLignesBrutes; }
    public void setNbLignesBrutes(int nbLignesBrutes) { this.nbLignesBrutes = nbLignesBrutes; }

    public int getNbLignesEncoded() { return nbLignesEncoded; }
    public void setNbLignesEncoded(int nbLignesEncoded) { this.nbLignesEncoded = nbLignesEncoded; }

    public String getCheminCsvTrace() { return cheminCsvTrace; }
    public void setCheminCsvTrace(String cheminCsvTrace) { this.cheminCsvTrace = cheminCsvTrace; }

    public String getCheminCsvTraceEncoded() { return cheminCsvTraceEncoded; }
    public void setCheminCsvTraceEncoded(String cheminCsvTraceEncoded) { this.cheminCsvTraceEncoded = cheminCsvTraceEncoded; }

    public String getSince() { return since; }
    public void setSince(String since) { this.since = since; }

    public String getUntil() { return until; }
    public void setUntil(String until) { this.until = until; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public String getErreurApi() { return erreurApi; }
    public void setErreurApi(String erreurApi) { this.erreurApi = erreurApi; }
}
