package org.example.vinany.config;

import org.example.vinany.exception.CompteException;
import org.example.vinany.exception.ResourceNotFoundException;
import org.example.vinany.services.interfaces.CompteService;
import org.example.vinany.services.interfaces.PageService;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ConfigurableApplicationContext;

import java.util.Arrays;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiFunction;

/**
 * Commandes du responsable, lancées sur le poste. Elles affichent leur résultat puis s'arrêtent
 * sans ouvrir de port HTTP.
 *
 * <pre>
 * --reinitialiser-mot-de-passe=identifiant  affiche une seule fois un mot de passe provisoire
 * --reprendre-jeton=identifiant             chiffre le jeton que l'ancienne version gardait en clair
 * --rechiffrer-jetons                       applique la clé active aux jetons déjà chiffrés
 * </pre>
 */
public final class CommandesLocales {

    private static final Map<String, BiFunction<ApplicationContext, String, String>> COMMANDES = Map.of(
            "--reinitialiser-mot-de-passe", CommandesLocales::reinitialiserMotDePasse,
            "--reprendre-jeton", CommandesLocales::reprendreJeton,
            "--rechiffrer-jetons", (contexte, sansValeur) -> "Jetons rechiffrés : "
                    + contexte.getBean(PageService.class).rechiffrerJetons());

    private CommandesLocales() {
    }

    /** Renvoie le code de sortie si une commande est demandée, sinon rien. */
    public static Optional<Integer> executer(Class<?> application, String[] args) {
        return Arrays.stream(args)
                .map(a -> a.split("=", 2))
                .filter(a -> COMMANDES.containsKey(a[0]))
                .findFirst()
                .map(a -> executer(application, COMMANDES.get(a[0]), a.length == 2 ? a[1] : ""));
    }

    private static int executer(Class<?> application, BiFunction<ApplicationContext, String, String> commande,
                                String valeur) {
        // Le port -1 garde le contexte web nécessaire à la configuration, sans écouter le réseau.
        try (ConfigurableApplicationContext contexte = SpringApplication.run(application, "--server.port=-1")) {
            String resultat = commande.apply(contexte, valeur);
            System.out.println();
            System.out.println(resultat);
            return 0;
        } catch (ResourceNotFoundException | CompteException e) {
            System.err.println(e.getMessage());
            return 1;
        }
    }

    private static String reinitialiserMotDePasse(ApplicationContext contexte, String identifiant) {
        String provisoire = contexte.getBean(CompteService.class).reinitialiserMotDePasse(identifiant);
        return "Mot de passe provisoire de " + identifiant + " : " + provisoire + System.lineSeparator()
                + "Il ne sera plus affiché. Vinany demandera de le remplacer à la prochaine connexion.";
    }

    private static String reprendreJeton(ApplicationContext contexte, String identifiant) {
        return "Jeton chiffré pour la page " + contexte.getBean(PageService.class).reprendreAncienJeton(identifiant)
                + ". L'ancienne valeur en clair est effacée.";
    }
}
