package org.example.vinany.config;

/** Droits recalculés à chaque requête à partir de la base, jamais conservés dans la session. */
public final class Droits {

    /** Le mot de passe provisoire n'a pas encore été remplacé. */
    public static final String MOT_DE_PASSE_A_CHANGER = "MOT_DE_PASSE_A_CHANGER";

    /** Le compte peut utiliser l'application. L'accès aux données se décide par page, voir AccesPageActive. */
    public static final String COMPTE_PRET = "COMPTE_PRET";

    private Droits() {
    }
}
