package org.example.vinany.services;

import org.example.vinany.exception.CompteException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Chiffre les jetons de page avec AES-GCM et une clé de 256 bits gardée hors de la base.
 * Le rattachement est lié au résultat : un jeton recopié sur une autre ligne devient illisible.
 */
@Service
public class ChiffrementJetons {

    public record JetonChiffre(byte[] contenu, byte[] nonce, String versionCle) {}

    private static final String ALGORITHME = "AES/GCM/NoPadding";
    private static final int TAILLE_CLE = 32;
    private static final int TAILLE_NONCE = 12;
    private static final int TAILLE_CONTROLE = 128;

    private final String cleActive;
    private final Map<String, SecretKeySpec> cles;
    private final SecureRandom alea = new SecureRandom();

    /** Une configuration incomplète ou mal formée arrête le démarrage. Sans clé, aucun jeton n'est enregistré. */
    public ChiffrementJetons(@Value("${app.jetons.cle-active:}") String cleActive,
                             @Value("${app.jetons.cles:}") String cles) {
        this.cleActive = cleActive.trim();
        this.cles = lire(cles);
        if (this.cleActive.isEmpty() ? !this.cles.isEmpty() : !this.cles.containsKey(this.cleActive)) {
            throw new IllegalStateException(
                    "VINANY_TOKEN_KEY_ID doit désigner une des clés de VINANY_TOKEN_KEYS.");
        }
    }

    public boolean estDisponible() {
        return !cleActive.isEmpty();
    }

    public String cleActive() {
        return cleActive;
    }

    /** À appeler avant de demander une vérification à Meta, pour ne pas l'interroger inutilement. */
    public void exigerDisponible() {
        if (!estDisponible()) {
            throw new CompteException(HttpStatus.SERVICE_UNAVAILABLE, "CHIFFREMENT_INDISPONIBLE",
                    "Aucune clé de chiffrement n'est configurée. Le responsable du pilote doit en créer une "
                            + "avant d'enregistrer un jeton.");
        }
    }

    public JetonChiffre chiffrer(String jeton, UUID rattachement) {
        exigerDisponible();
        byte[] nonce = new byte[TAILLE_NONCE];
        alea.nextBytes(nonce);
        try {
            Cipher c = preparer(Cipher.ENCRYPT_MODE, cles.get(cleActive), nonce, rattachement, cleActive);
            return new JetonChiffre(c.doFinal(jeton.getBytes(StandardCharsets.UTF_8)), nonce, cleActive);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Chiffrement impossible", e);
        }
    }

    public String dechiffrer(JetonChiffre jeton, UUID rattachement) {
        SecretKeySpec cle = cles.get(jeton.versionCle());
        if (cle == null) throw illisible();
        try {
            Cipher c = preparer(Cipher.DECRYPT_MODE, cle, jeton.nonce(), rattachement, jeton.versionCle());
            return new String(c.doFinal(jeton.contenu()), StandardCharsets.UTF_8);
        } catch (GeneralSecurityException | IllegalArgumentException e) {
            throw illisible();
        }
    }

    private static Cipher preparer(int mode, SecretKeySpec cle, byte[] nonce, UUID rattachement, String versionCle)
            throws GeneralSecurityException {
        Cipher c = Cipher.getInstance(ALGORITHME);
        c.init(mode, cle, new GCMParameterSpec(TAILLE_CONTROLE, nonce));
        c.updateAAD((versionCle + "|" + rattachement).getBytes(StandardCharsets.UTF_8));
        return c;
    }

    private static CompteException illisible() {
        return new CompteException(HttpStatus.CONFLICT, "JETON_ILLISIBLE",
                "Le jeton enregistré est illisible avec les clés de ce poste. Renouvelez-le depuis la fiche de la page.");
    }

    /** Format : identifiant:cléEnBase64, séparés par des virgules. Les messages ne citent jamais la valeur. */
    private static Map<String, SecretKeySpec> lire(String cles) {
        Map<String, SecretKeySpec> lues = new HashMap<>();
        for (String entree : cles.split(",")) {
            if (entree.isBlank()) continue;
            String[] parties = entree.trim().split(":", 2);
            if (parties.length != 2 || !parties[0].matches("[A-Za-z0-9._-]{1,50}")) {
                throw new IllegalStateException("VINANY_TOKEN_KEYS : format attendu identifiant:cléEnBase64.");
            }
            byte[] octets;
            try {
                octets = Base64.getDecoder().decode(parties[1].trim());
            } catch (IllegalArgumentException e) {
                throw new IllegalStateException("VINANY_TOKEN_KEYS : la clé " + parties[0] + " n'est pas en Base64.");
            }
            if (octets.length != TAILLE_CLE) {
                throw new IllegalStateException("VINANY_TOKEN_KEYS : la clé " + parties[0] + " doit faire 32 octets.");
            }
            if (lues.put(parties[0], new SecretKeySpec(octets, "AES")) != null) {
                throw new IllegalStateException("VINANY_TOKEN_KEYS : la clé " + parties[0] + " apparaît deux fois.");
            }
        }
        return lues;
    }
}
