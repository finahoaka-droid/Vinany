package org.example.vinany.services;

import org.example.vinany.dto.ConfigurationFacebookInfo;
import org.example.vinany.models.ConfigurationFacebook;
import org.example.vinany.repositories.ConfigurationFacebookRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * Fournit l'identifiant de la Page et le token utilisés par l'API Graph.
 *
 * Ordre de priorité :
 *   1. la configuration saisie dans l'interface (table configuration_facebook) ;
 *   2. à défaut, les variables d'environnement FACEBOOK_ACCESS_TOKEN et FACEBOOK_PAGE_ID
 *      (ancien fonctionnement, gardé pour ne rien casser).
 *
 * La valeur est gardée en mémoire : la collecte lit le token pour chaque publication,
 * inutile d'interroger la base à chaque appel. Elle est rechargée après chaque enregistrement.
 */
@Service
public class FacebookConfigService {

    public static final String SOURCE_INTERFACE     = "INTERFACE";
    public static final String SOURCE_ENVIRONNEMENT = "ENVIRONNEMENT";
    public static final String SOURCE_AUCUNE        = "AUCUNE";

    /** Configuration effective, immuable : pageId, token, nom, source, date. */
    private record Snapshot(String pageId, String accessToken, String nomPage,
                            String source, LocalDateTime dateModification) {}

    private final ConfigurationFacebookRepository repository;
    private final String envAccessToken;
    private final String envPageId;

    private volatile Snapshot cache;

    public FacebookConfigService(ConfigurationFacebookRepository repository,
                                 @Value("${facebook.access-token:}") String envAccessToken,
                                 @Value("${facebook.page-id:}") String envPageId) {
        this.repository     = repository;
        this.envAccessToken = envAccessToken == null ? "" : envAccessToken.trim();
        this.envPageId      = envPageId == null ? "" : envPageId.trim();
    }

    public String getPageId()      { return snapshot().pageId(); }
    public String getAccessToken() { return snapshot().accessToken(); }

    public boolean estConfiguree() {
        Snapshot s = snapshot();
        return !s.pageId().isEmpty() && !s.accessToken().isEmpty();
    }

    /** Informations affichables : le token n'est jamais renvoyé en entier. */
    public ConfigurationFacebookInfo getInfo() {
        Snapshot s = snapshot();
        return new ConfigurationFacebookInfo(
                estConfiguree(),
                s.source(),
                s.pageId().isEmpty() ? null : s.pageId(),
                s.nomPage(),
                masquer(s.accessToken()),
                s.dateModification()
        );
    }

    /** Enregistre la configuration (le token doit avoir été vérifié avant). */
    @Transactional
    public ConfigurationFacebookInfo enregistrer(String pageId, String accessToken, String nomPage) {
        ConfigurationFacebook conf = repository.findById(ConfigurationFacebook.ID_UNIQUE)
                .orElseGet(ConfigurationFacebook::new);
        conf.setId(ConfigurationFacebook.ID_UNIQUE);
        conf.setPageId(pageId);
        conf.setAccessToken(accessToken);
        conf.setNomPage(nomPage);
        conf.setDateModification(LocalDateTime.now());
        repository.save(conf);
        cache = null; // relu au prochain appel
        return getInfo();
    }

    private Snapshot snapshot() {
        Snapshot s = cache;
        if (s == null) {
            s = charger();
            cache = s;
        }
        return s;
    }

    private Snapshot charger() {
        ConfigurationFacebook conf = repository.findById(ConfigurationFacebook.ID_UNIQUE).orElse(null);
        if (conf != null && notBlank(conf.getPageId()) && notBlank(conf.getAccessToken())) {
            return new Snapshot(conf.getPageId(), conf.getAccessToken(), conf.getNomPage(),
                    SOURCE_INTERFACE, conf.getDateModification());
        }
        if (!envAccessToken.isEmpty() && !envPageId.isEmpty()) {
            return new Snapshot(envPageId, envAccessToken, null, SOURCE_ENVIRONNEMENT, null);
        }
        return new Snapshot("", "", null, SOURCE_AUCUNE, null);
    }

    /** « EAAbcd…wxyz » : assez pour reconnaître le token, pas assez pour l'utiliser. */
    static String masquer(String token) {
        if (token == null || token.isEmpty()) return null;
        if (token.length() <= 12) return "••••";
        return token.substring(0, 6) + "…" + token.substring(token.length() - 4);
    }

    private static boolean notBlank(String s) { return s != null && !s.isBlank(); }
}
