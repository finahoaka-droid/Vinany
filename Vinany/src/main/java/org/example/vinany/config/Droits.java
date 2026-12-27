package org.example.vinany.config;

/** Droits recalculés à chaque requête à partir de la base, jamais conservés dans la session. */
public final class Droits {

    /** Le mot de passe provisoire n'a pas encore été remplacé. */
    public static final String MOT_DE_PASSE_A_CHANGER = "MOT_DE_PASSE_A_CHANGER";

    /** Le compte peut utiliser l'application. */
    public static final String COMPTE_PRET = "COMPTE_PRET";

    /**
     * Le compte peut lire et modifier les données globales. En phase 1, seul le compte destinataire de la
     * reprise possède une page. À remplacer par le contrôle du rattachement avant que d'autres comptes
     * puissent créer une page.
     */
    public static final String ACCES_DONNEES = "ACCES_DONNEES";

    private Droits() {
    }
}
