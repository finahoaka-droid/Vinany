package org.example.vinany.config;

import org.example.vinany.exception.ResourceNotFoundException;
import org.example.vinany.services.interfaces.CompteService;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;

import java.util.Arrays;
import java.util.Optional;

/**
 * Commande locale du responsable : --reinitialiser-mot-de-passe=identifiant.
 * Affiche une seule fois un mot de passe provisoire, puis s'arrête sans ouvrir de port HTTP.
 */
public final class ReinitialisationMotDePasse {

    private static final String OPTION = "--reinitialiser-mot-de-passe=";

    private ReinitialisationMotDePasse() {
    }

    public static Optional<String> identifiantDemande(String[] args) {
        return Arrays.stream(args).filter(a -> a.startsWith(OPTION)).map(a -> a.substring(OPTION.length())).findFirst();
    }

    public static int executer(Class<?> application, String identifiant) {
        // Le port -1 garde le contexte web nécessaire à la configuration, sans écouter le réseau.
        try (ConfigurableApplicationContext contexte = SpringApplication.run(application, "--server.port=-1")) {
            String provisoire = contexte.getBean(CompteService.class).reinitialiserMotDePasse(identifiant);
            System.out.println();
            System.out.println("Mot de passe provisoire de " + identifiant + " : " + provisoire);
            System.out.println("Il ne sera plus affiché. Vinany demandera de le remplacer à la prochaine connexion.");
            return 0;
        } catch (ResourceNotFoundException e) {
            System.err.println("Aucun compte ne porte l'identifiant " + identifiant + ".");
            return 1;
        }
    }
}
