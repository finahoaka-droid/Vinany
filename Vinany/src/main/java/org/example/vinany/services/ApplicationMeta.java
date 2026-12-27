package org.example.vinany.services;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Application Meta du pilote. Sans identifiant et sans clé, seule la saisie manuelle d'un jeton est proposée. */
@Slf4j
@Component
public class ApplicationMeta {

    /** La fenêtre de consentement s'ouvre chez Meta, ou sur un serveur de test de ce poste. */
    private static final String SERVEURS_ADMIS = "https://www\\.facebook\\.com|http://(localhost|127\\.0\\.0\\.1):\\d{1,5}";
    /** Meta admet HTTP sur localhost, pour une application en mode développement. */
    private static final String RETOURS_ADMIS = "(https://[^\\s?#]+|http://localhost(:\\d{1,5})?)/[^\\s?#]+";

    private final String id;
    private final String secret;
    private final String retour;
    private final String dialogue;

    public ApplicationMeta(@Value("${app.meta.app-id:}") String id,
                           @Value("${app.meta.app-secret:}") String secret,
                           @Value("${app.meta.redirect-uri}") String retour,
                           @Value("${app.meta.dialog-url}") String serveur,
                           @Value("${app.meta.graph-version}") String version) {
        this.id = id.trim();
        this.secret = secret.trim();
        this.retour = retour.trim();
        if (!this.id.matches("\\d{0,30}")) {
            throw new IllegalStateException("META_APP_ID ne contient que des chiffres.");
        }
        if (!this.retour.matches(RETOURS_ADMIS)) {
            throw new IllegalStateException("META_REDIRECT_URI doit être en HTTPS, ou en HTTP sur localhost.");
        }
        if (!serveur.matches(SERVEURS_ADMIS)) {
            throw new IllegalStateException("META_DIALOG_URL doit désigner https://www.facebook.com ou un serveur local.");
        }
        this.dialogue = serveur + "/" + version + "/dialog/oauth";
        if (this.id.isEmpty() != this.secret.isEmpty()) {
            log.warn("Ajout via Facebook désactivé : META_APP_ID et META_APP_SECRET sont nécessaires tous les deux.");
        }
    }

    public boolean estConfiguree() {
        return !id.isEmpty() && !secret.isEmpty();
    }

    String id() { return id; }

    String secret() { return secret; }

    String retour() { return retour; }

    String dialogue() { return dialogue; }

    /** Autorisation serveur de l'application, demandée par /debug_token. */
    String jeton() { return id + "|" + secret; }
}
