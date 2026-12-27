# Consignes Vinany

Le contexte ci-dessous est proposé à la validation de Nomena. Les commandes retenues sont celles du dépôt, avec Maven, npm et une vérification au navigateur.

## Contexte du projet

Vinany analyse les publications d'une page Facebook pour estimer les réactions, les commentaires et les vues d'un brouillon. L'utilisateur peut aussi choisir des tranches cibles pour obtenir des profils de référence ou des suggestions. La publication automatique sur Facebook ne fait pas partie du parcours actuel.

Lire le [README racine](README.md) pour l'installation et [Fonctionnalites.txt](Fonctionnalites.txt) pour les attentes initiales. Recouper les descriptions historiques avec les contrôleurs, les services, les tests et l'interface. Par exemple, la sélection des modèles repose aujourd'hui sur la validation chronologique.

## Repères de développement

Le code Java se trouve dans `Vinany/src/main/java/org/example/vinany/`, le code Vue dans `VinanyWebapp/src/`. Partir de l'écran concerné et suivre la requête jusqu'au stockage.

| Parcours | Interface | Backend |
| --- | --- | --- |
| Comptes et session | `views/public`, `views/compte`, `useSessionStore`, `router/gardes.ts`, `services/http.ts` | `AuthController`, `DefaultCompteService`, `SessionCompteService`, `SecurityConfig` |
| Pages et jetons | `views/pages`, `components/page`, `usePagesStore`, `useChangementPage`, `useFacebook` | `PagesController`, `DefaultPageService`, `ChiffrementJetons`, `AccesPageActive`, `FacebookController`, `AutorisationsFacebook`, `ConnexionMeta` |
| Collecte | `views/collecte`, `useCollecte`, `CollecteService.ts` | `CollecteController`, `FacebookGraphApiService`, `CollecteService`, `ExecutionService`, `FichiersPage` |
| Encodage et apprentissage | `views/entrainement`, `useEntrainement` | `FacebookEncoderService`, `ClassesFacebook`, `WekaEntrainementService`, `ModelQuality`, `VerdictFiabilite`, `FicheModele` |
| Prédiction | `views/simulation`, `useSimulation`, `useVersionsModeles` | `ModelesPage`, `SimulationRequest.toRawMap`, `FacebookEncoder.encodeRow`, `SimulationService` |
| Conseils | `views/recommandation`, `useRecommandation` | `ModelesPage`, `RecommandationService`, `FacebookSupportAnalysis`, `FacebookInverseOptimizer`, `FacebookSuggestionEngine` |
| Listes et fiches | `router/entities`, `entities`, `models`, `services/api.ts` | `controllers`, `services`, `specification`, `repositories`, `DefaultColumnVisibilityService` |

Les appels métier renvoient directement les objets de réponse. Les opérations sur les entités utilisent généralement `RestResponse`. Préserver les deux contrats et les alias publics. Pour une nouvelle page, vérifier `router/routes.ts`, `config/navigations.ts` et les liens d'accueil.

## Règles de modification

- Vérifier `git status --short` avant et après le travail. Préserver les modifications locales, les fichiers non suivis, les configurations et les CSV existants. Garder les changements limités à la demande.
- Privilégier un code moderne, lisible et rétrocompatible avec Java 21 et Vue 3. Respecter les conventions des fichiers voisins. En TypeScript, suivre Prettier avec guillemets simples, sans point-virgule et largeur de 100 caractères.
- Réutiliser les composants, les couleurs et la typographie du [système graphique](VinanyWebapp/DESIGN_SYSTEM.md). Comparer le résultat à `/design-system` en thèmes clair et sombre.
- Pour une évolution de schéma, vérifier à la fois l'installation neuve et une base existante. Prévoir une migration adaptée dans `Vinany/sql/`. Ne jamais réinitialiser une base de travail pour faire passer un test.
- Documenter les changements de configuration, les nouvelles commandes et les évolutions du parcours. Demander à Nomena de valider les changements de contexte métier.

## Conventions de code

Ces conventions sont celles du dépôt. Les conserver pour tout ajout, y compris les comptes, les pages et les jetons du [pilote](docs/pilote/Conception%20technique%20de%20Vinany.md).

Côté Java :

- Documenter chaque contrôleur dans Swagger avec `@Tag`. Décrire chaque route avec `@Operation`, ses réponses avec `@ApiResponses`, y compris les erreurs attendues, et ses paramètres avec `@Parameter`. Décrire les champs des DTO avec `@Schema`, sans exemple contenant un vrai secret.
- Garder la répartition entre `controllers`, `services`, `repositories`, `models`, `dto` et `specification`. Pour une ressource avec liste et fiche, reprendre le modèle existant : interface dans `services/interfaces`, implémentation `Default...Service`, objet `...Search` et `...Specification`.
- Injecter les dépendances par constructeur avec des champs `private final`. Ne pas utiliser `@Autowired`.
- Écrire les entités avec les annotations JPA, `@Getter` et `@Setter` de Lombok. Nommer explicitement les tables et les colonnes. Ne pas exposer dans l'API une entité contenant un secret, utiliser un DTO.
- Valider les entrées avec `@Valid` et les annotations Jakarta, avec des messages en français.
- Lever des exceptions dédiées et les traiter dans `GlobalExceptionHandler`. Ne pas renvoyer de détail interne.
- Placer les listes de valeurs du schéma dans des tables de référence liées par clé étrangère, sans `CHECK` énumérant des valeurs ni type `ENUM`.

Côté Vue :

- Utiliser `<script setup lang="ts">`. Placer les appels HTTP dans `services`, la logique d'écran dans `composables`, l'état partagé dans `stores` et les types dans `models`.
- Réutiliser les composants existants et placer les nouveaux textes dans `lang/french.ts`.

## Cohérence des données

1. Conserver `fb_post_id` comme clé de rapprochement. Les identifiants techniques des deux tables sont indépendants. Vérifier qu'une collecte répétée met à jour les publications existantes.
2. Préserver la date UTC, les caractéristiques en heure locale et le traitement des mesures absentes. Vérifier les fenêtres de 7 et 30 jours et le cas de la première publication.
3. Pour chaque nouvelle variable, suivre le chemin complet depuis le formulaire ou Meta jusqu'aux entités, au CSV, à l'en-tête Weka et à la prédiction. Comparer les deux encodeurs sur une même publication. Garder les mesures cibles et `rang_post` hors des variables explicatives.
4. Vérifier les modèles déjà enregistrés après tout changement de sérialisation ou d'attributs. Si un réentraînement devient nécessaire, expliciter la raison et la procédure. Distinguer stockage, fiabilité et validation sur de nouvelles données. Augmenter `FacebookEncoder.VERSION` si l'encodage change.
5. Passer par `ModelesPage` pour choisir un modèle. Un choix explicite invalide est refusé, jamais remplacé. Garder les identifiants de modèles hors de `toRawMap`.

## Commandes de référence

Configurer PostgreSQL et `application.yml` selon le [README](README.md). Le test `VinanyApplicationTests` charge Spring et nécessite une connexion. Utiliser une base dédiée, désignée par `DB_TEST_URL`. Les tests de comptes, de pages et de données y écrivent, avec Meta simulé (`MetaSimulee`).

| Répertoire | Action | Commande |
| --- | --- | --- |
| `Vinany/` | Version de Java et Maven | `sh ./mvnw -v` |
| `Vinany/` | Tests Java | `sh ./mvnw test` |
| `Vinany/` | Compilation avec tests | `sh ./mvnw package` |
| `Vinany/` | API locale | `sh ./mvnw spring-boot:run` |
| `VinanyWebapp/` | Dépendances verrouillées | `npm ci` |
| `VinanyWebapp/` | Tests Vue | `npm run test:unit -- --run` |
| `VinanyWebapp/` | Types et production | `npm run build` |
| `VinanyWebapp/` | Interface locale | `npm run serve -- --strictPort` |

Pour un contrôle sans réécriture, utiliser `npm run serve` et `npx eslint .`. Les scripts `dev`, `format` et `lint` peuvent modifier les sources. Laisser `VITE_APP_API_URL` vide ou à `/vinany` pour passer par le proxy de Vite. Isoler les sorties de collecte dans `CSV_OUTPUT_DIR` et surveiller les modifications de `config/column-visibility.json`.

## Recette navigateur

Tester dans le navigateur dès que possible, avant et après la modification. Adapter les vérifications au périmètre et rejouer le parcours complet si le changement touche plusieurs étapes.

1. Ouvrir [l'accueil](http://localhost:5173/home) et les écrans affectés. Vérifier les erreurs de console et les réponses HTTP en cas d'anomalie.
2. Sur une base neuve, vérifier l'inscription, la connexion, la déconnexion et la fermeture des écrans de données. Avec un compte qui possède des données, lancer l'entraînement puis une prédiction. Contrôler le rapport, les tranches et les avertissements.
3. Avec des données de test, comparer les volumes bruts et encodés, vérifier les fiches, la recherche, la pagination et l'export si concernés. Contrôler les modèles ajoutés après chaque entraînement.
4. Tester Recommander et Suggérer, avec et sans correspondances suffisantes. Distinguer le nombre de publications observées des trois profils maximum affichés.
5. Pour une collecte réelle, utiliser une page et un jeton autorisés. Vérifier la progression, les avertissements, le second passage sur la même période et les fichiers produits.

Rapporter séparément les résultats des tests, les parcours simulés et les appels réels à Meta. Une démonstration sur données fictives ne valide pas la qualité prédictive.

## Limites connues

Constats à réévaluer après modification.

- `npx eslint .` signale 33 erreurs anciennes, surtout des imports inutilisés dans les écrans générés. Ne pas en ajouter.
- L'entraînement calcule une page à la fois sur tout le serveur. L'interface passe par `/entrainement/lancer-async`, la route synchrone reste disponible.
- La simulation peut prédire des vues pour une photo. L'optimisation inverse restreint l'objectif de vues aux vidéos et albums. Clarifier la règle métier avant de l'uniformiser.
- Une tâche interrompue par un arrêt du serveur ne reprend pas. Elle est abandonnée après deux minutes sans signe de vie.

## Sécurité des accès

Signaler toute nouvelle faille à Nomena et convenir avec lui du traitement.

- `SecurityConfig` refuse toute route par défaut. Les droits sont relus en base à chaque requête par `SessionCompteFilter`. Déclarer explicitement toute nouvelle route publique et l'ajouter aux tests de `ComptesIntegrationTest`. `CommandesLocales` regroupe les commandes du responsable. `CompteParDefaut` crée `admin` / `vinany`, un mot de passe public : ne pas ouvrir l'API au réseau tant que ce compte l'utilise.
- `AccesPageActive` vérifie que la page de l'en-tête `X-Vinany-Rattachement` appartient au compte, sinon 404. Toute requête sur les publications, les modèles ou les exécutions doit filtrer par `rattachement_id`, et toute méthode de service reçoit l'identifiant de la page. Ajouter chaque nouvelle lecture à `DonneesParPageIntegrationTest`. Passer par `ExecutionService` pour une tâche longue et appeler `exigerActive` dans la transaction qui enregistre.
- Transmettre un `AccesPage` à chaque appel vers Meta. Ne pas garder de page ou de jeton dans un service partagé.
- Côté Vue, passer par `services/http.ts` pour tout appel, afin de garder le jeton CSRF, la page active et la fin de session. Déclarer une route `donnees` si elle lit des publications ou des modèles. Conserver une écoute locale pour les essais.
- Les jetons sont chiffrés dans `acces_facebook`, avec une clé lue dans `VINANY_TOKEN_KEYS`. Ne jamais les renvoyer, même partiellement, ni les écrire dans un message ou un journal. Sur une ancienne base, `configuration_facebook.access_token` reste en clair jusqu'à la commande `--reprendre-jeton`. Exclure secrets, journaux sensibles et sauvegardes des commits et des captures.
- Le consentement Facebook garde les jetons dans la session du serveur (`AutorisationsFacebook`), jamais en base avant confirmation. `/facebook/retour` est publique : elle n'appelle Meta que pour un `state` connu de la session et ne renvoie qu'une redirection interne. Ajouter tout nouveau cas à `FacebookIntegrationTest`.
- `ModelQuality.deserialiser` relit des objets Java depuis la base. Les modèles viennent uniquement de l'entraînement : l'API n'accepte, ne renvoie et n'exporte aucun binaire. Conserver cette règle et réserver les essais aux modèles produits par une source de confiance.

## Style des échanges

Écrire en français naturel et direct. Utiliser des titres nominaux de deux à cinq mots, une ponctuation sobre et peu de gras. Réserver les listes aux étapes et énumérations techniques. Éviter les tirets longs dans les incises et réserver le point médian aux libellés d'interface compacts sur une ligne.
