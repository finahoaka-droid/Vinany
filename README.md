# Projet Vinany

Vinany est un prototype destiné aux community managers qui préparent une publication Facebook. À partir de l'historique d'une page, l'application estime les tranches de réactions, de commentaires et de vues d'un brouillon. Elle peut aussi rechercher des profils de publications adaptés à un objectif ou proposer des changements au brouillon. Elle ne publie rien sur Facebook.

**Pour essayer sans jeton**, démarrez les deux applications sur une base neuve, puis ouvrez Entraînement et Prédiction. Le CSV fourni suffit à ces deux étapes. La recommandation nécessite aussi des publications en base.

## Démarrage rapide

Si la base `vinany` est déjà prête, passez directement au [backend](#configuration-du-backend). Pour une première installation, consultez la [création de la base](#nouvelle-base-postgresql).

| Service | Adresse locale | Contrôle |
| --- | --- | --- |
| Interface | [Accueil](http://localhost:5173/home) | Les liens vers la collecte, la prédiction et les données sont visibles. |
| API | [Swagger UI](http://127.0.0.1:9000/vinany/swagger-ui/index.html) | La documentation des routes se charge. |
| PostgreSQL | `localhost:5432/vinany` | La [configuration Facebook](http://127.0.0.1:9000/vinany/configuration/facebook) répond même si aucune page n'est connectée. |

## Architecture du projet

```mermaid
flowchart LR
    UI[Vue 3 et TypeScript] -->|HTTP| API[Spring Boot]
    API -->|Collecte| Meta[Facebook Graph API]
    Meta -->|Publications et mesures| Enc[Encodage Java]
    Enc --> DB[(PostgreSQL)]
    DB -->|Historique encodé| CSV[CSV chronologique]
    CSV --> Weka[Entraînement Weka]
    Weka -->|Modèles et rapports| DB
    DB -->|Modèles et observations| API
    API -->|Prédictions et suggestions| UI
```

| Emplacement | Rôle |
| --- | --- |
| [VinanyWebapp/src](VinanyWebapp/src/) | Vue 3, Vue Router, Pinia, Axios et Vite. Les vues appellent les services HTTP via les fonctions de `composables/`. |
| [Vinany/src/main/java/org/example/vinany](Vinany/src/main/java/org/example/vinany/) | Spring Boot 3.3.6. Contrôleurs REST, services, accès JPA aux publications et calculs Weka 3.8.6. |
| [create.sql](create.sql) et [Vinany/sql](Vinany/sql/) | Création de la base et migrations PostgreSQL. |
| [Vinany/output](Vinany/output/) | Traces de collectes et fichier d'entraînement. Plusieurs CSV sont suivis par Git. |
| [Vinany/config/column-visibility.json](Vinany/config/column-visibility.json) | Colonnes visibles dans les listes et les fiches. Le serveur relit ce fichier et peut le modifier. |

## Installation locale

Prévoyez un JDK 21, PostgreSQL avec `psql`, Node.js `^20.19.0 || >=22.12.0` et npm. Le dépôt inclut Maven Wrapper 3.9.9. Les commandes ci-dessous partent de la racine du dépôt sous macOS ou Linux. Sur macOS, `export JAVA_HOME=$(/usr/libexec/java_home -v 21)` sélectionne le JDK 21.

### Nouvelle base PostgreSQL

Cette étape concerne uniquement une installation neuve. [create.sql](create.sql) contient la création de la base et des quatre premières tables, sans changement automatique de connexion. Les scripts [01](Vinany/sql/01_comptes_et_pages.sql) et [02](Vinany/sql/02_executions_et_liens.sql) ajoutent les comptes, les pages et les exécutions. Dans pgAdmin, exécutez la première instruction, reconnectez-vous à `vinany`, puis exécutez les instructions `CREATE TABLE` et les deux scripts. Avec `psql`, depuis la racine du dépôt, utilisez les commandes suivantes.

```sh
export PGHOST=localhost PGPORT=5432 PGUSER=postgres
createdb vinany &&
sed -n '/^CREATE TABLE/,$p' create.sql | psql -X -v ON_ERROR_STOP=1 -1 -d vinany -f - &&
psql -X -v ON_ERROR_STOP=1 -d vinany -f Vinany/sql/01_comptes_et_pages.sql &&
psql -X -v ON_ERROR_STOP=1 -d vinany -f Vinany/sql/02_executions_et_liens.sql
psql -X -d vinany -c '\dt'
```

| Table | Contenu |
|---|---|
| `donnees_facebook_brutes` | Publications collectées, avant encodage |
| `donnees_facebook_encoded` | Variables encodées et classes calculées |
| `modeles_classification_facebook` | Modèles Weka entraînés |
| `configuration_facebook` | Page connectée et token de Page |

Hibernate laisse le schéma intact (`ddl-auto: none`). Pour une ancienne installation, comparez le schéma existant aux [migrations](Vinany/sql/) avant d'appliquer les changements nécessaires.

Pour une base qui contient déjà des publications, sauvegardez-la, exécutez 01 et 02, puis [03](Vinany/sql/03_reprise_controlee.sql) avec le compte destinataire. L'en-tête du script donne la commande. N'exécutez pas encore [04](Vinany/sql/04_contraintes_et_bascule.sql) : l'application actuelle ne fonctionnerait plus.

### Configuration du backend

Depuis la racine, créez le fichier local une seule fois. Si `Vinany/.env` existe déjà, modifiez-le sans le remplacer.

```sh
cp -n Vinany/.env.example Vinany/.env
chmod 600 Vinany/.env
```

Renseignez `DB_PASSWORD` dans `Vinany/.env` et adaptez `DB_URL` et `DB_USERNAME` à votre poste. Le [modèle partagé](Vinany/.env.example) utilise `jdbc:postgresql://localhost:5432/vinany` et le rôle `postgres`. Le [fichier Spring](Vinany/src/main/resources/application.yml) charge le fichier local au démarrage. Spring Data et Weka ouvrent des connexions distinctes avec les mêmes paramètres PostgreSQL par défaut. Les variables d'environnement du processus sont prioritaires.

Dans un premier terminal, lancez le backend depuis `Vinany/` pour utiliser les chemins attendus de `config/` et `output/`.

```sh
cd Vinany
sh ./mvnw -v
sh ./mvnw spring-boot:run
```

Vérifiez que Maven utilise Java 21. Sous Windows, utilisez `Copy-Item Vinany\.env.example Vinany\.env` si le fichier est absent, puis `.\mvnw.cmd spring-boot:run` depuis `Vinany/`. Gardez ce terminal ouvert.

### Démarrage du frontend

Dans un second terminal, depuis la racine du dépôt, définissez explicitement l'URL de l'API. Les exports CSV l'utilisent directement. Pour la conserver, placez la ligne `VITE_APP_API_URL=http://127.0.0.1:9000/vinany` dans `VinanyWebapp/.env.local`.

```sh
cd VinanyWebapp
npm ci
export VITE_APP_API_URL=http://127.0.0.1:9000/vinany
npm run serve -- --strictPort
```

Ouvrez [Vinany](http://localhost:5173/). `npm run dev` reformate les sources avant de démarrer. `npm run serve` lance Vite directement. Arrêtez les deux serveurs avec Ctrl+C dans leurs terminaux respectifs.

## Parcours métier

### Collecte Facebook

1. Sur [Collecte](http://localhost:5173/collecte), saisissez l'identifiant et le jeton de la page obtenus auprès de Meta, puis cliquez sur « Vérifier et enregistrer ». Pour renouveler le jeton, utilisez le même formulaire. Le serveur vérifie l'identité de la page auprès de Meta avant d'enregistrer la configuration unique. Elle prime sur `FACEBOOK_PAGE_ID` et `FACEBOOK_ACCESS_TOKEN`.
2. Choisissez une période. Le serveur parcourt les résultats paginés de l’API Graph de Meta (v27.0), trie les publications et calcule les caractéristiques du texte, du média, de l'horaire et de la fréquence de publication. Les compteurs à 7 et 30 jours dépendent de la période récupérée.
3. Vérifiez les créations, mises à jour et avertissements. Par défaut, la collecte écarte les publications de moins de sept jours et celles dont les réactions ou les commentaires sont indisponibles. Les vues sont obligatoires pour les vidéos et les albums. Une mesure absente reste distincte de zéro.
4. Comparez les listes brutes et encodées. Les premières contiennent les caractéristiques extraites, les secondes leurs valeurs numériques. Le service retrouve chaque publication par `fb_post_id`, recalcule les classes sur l'historique et écrit les traces du lot ainsi que `features_facebook_encoded.csv`.

La date de publication est enregistrée en UTC. Le jour et l'heure utilisés pour prédire sont calculés dans le fuseau `Indian/Antananarivo` par défaut. Un changement de page conserve l'historique et les modèles. Utilisez des bases distinctes pour isoler les pages.

### Entraînement Weka

Sur [Entraînement](http://localhost:5173/entrainement), lancez le calcul et consultez le rapport de chaque cible. Si la table encodée contient des lignes, Vinany régénère le CSV par ordre chronologique. Si elle est vide, il peut lire le CSV déjà présent. Cette lecture ne remplit aucune des deux tables de publications.

| Cible | Découpage |
| --- | --- |
| Réactions | `faible` jusqu'à la médiane incluse, `eleve` au-delà. |
| Commentaires | Même règle avec la médiane des publications ayant au moins un commentaire. |
| Vues | Seuils aux 33e et 66e centiles des mesures disponibles. Les seuils nuls ou identiques sont écartés. |

Weka compare un arbre J48 contraint et une forêt aléatoire sur cinq blocs chronologiques. Les seuils de chaque bloc sont calculés sur son passé. La validation croisée aléatoire sert de comparaison. Le verdict tient compte du volume, du gain sur la meilleure référence simple et de sa régularité.

**Un modèle enregistré peut être classé `NON_FIABLE` ou `INSUFFISANT`.** Chaque entraînement ajoute une version par cible entraînée. Le rapport affiché par `dernier-resultat` reste en mémoire jusqu'au redémarrage. Le modèle, son en-tête et son rapport sérialisés restent en base.

### Prédiction et recommandations

- [Prédiction](http://localhost:5173/simulation) transforme le brouillon en caractéristiques et charge le dernier modèle de chaque cible. L'écran indique la classe, sa probabilité et le verdict. Les modèles de réactions et de commentaires sont requis. En l'absence du modèle de vues, la classe reste inconnue.
- [Recommander](http://localhost:5173/recommandation) compte les publications qui ont atteint les classes demandées. À partir de cinq correspondances, le service classe les profils observés dédupliqués et en retourne au plus trois. Le score conjoint est la moyenne géométrique des probabilités des objectifs retenus.
- Le mode Suggérer compare un brouillon aux profils de référence et évalue les modifications une par une, puis ensemble pour les changements jugés utiles. Un gain estimé ne garantit pas un gain réel.

## Repères API

Les chemins suivants sont relatifs à `http://127.0.0.1:9000/vinany`. Le [contrat OpenAPI](http://127.0.0.1:9000/vinany/v3/api-docs) décrit les routes exposées. Plusieurs appels métier répondent HTTP 200 même en cas d'échec. Vérifiez `erreur`, `erreurApi` et les verdicts par cible.

| Fonction | Requêtes principales |
| --- | --- |
| Page Facebook | `GET` et `PUT /configuration/facebook`, `GET /collecte/test-connexion` |
| Collecte | `POST /collecte/lancer-async` avec `since` et `until` au format `AAAA-MM-JJ`, puis `GET /collecte/progression`. Variante synchrone `POST /collecte/lancer`. |
| Modèles | `POST /entrainement/lancer`, `GET /entrainement/dernier-resultat` |
| Simulation | `POST /simulation/predire` ou `POST /simulation/simuler` |
| Objectifs | `GET /recommandation/classes`, `GET /recommandation/classes/descriptions` |
| Conseils | `POST /recommandation/recommander`, `POST /recommandation/suggerer` avec `brouillon` pour le second mode |

Les écrans `/donneesFacebookBrutes`, `/donneesFacebookEncodeds` et `/modelesClassificationFacebooks` utilisent les mêmes chemins en minuscules côté API. Chaque ressource propose liste, détail, création, modification, suppression, recherche (`POST /search`) et export de la liste transmise (`POST /export/csv`).

### Exemple de prédiction

Après l'entraînement, cette requête simule une photo publiée le lundi à midi. Dans la réponse, comparez `reactions.classePredite`, `reactions.probabilite` et `reactions.fiabilite`. Une probabilité élevée pour cette photo peut coexister avec un verdict global `NON_FIABLE`.

```sh
curl -sS http://127.0.0.1:9000/vinany/simulation/predire \
  -H 'Content-Type: application/json' \
  -d '{"typePost":"photo","jourSemaine":"lundi","heurePublication":12}'
```

## Tests et compilation

Utilisez une base de test et les paramètres précédents. Depuis `Vinany/`, `sh ./mvnw test` exécute les tests et `sh ./mvnw package` produit le JAR avec les tests. Depuis `VinanyWebapp/`, `npm run test:unit -- --run` lance Vitest une fois et `npm run build` contrôle les types et produit `dist/`.

Pour éviter d'écraser le CSV suivi par Git, définissez `CSV_OUTPUT_DIR` sur un répertoire de travail avant de lancer le backend. Pour un essai sans Facebook, copiez-y d'abord `Vinany/output/features_facebook_encoded.csv`. Les traces et le fichier d'entraînement y seront écrits.

## Diagnostic local

| Symptôme | Vérification |
| --- | --- |
| Connexion PostgreSQL refusée | Contrôlez le port, le rôle et la base dans `Vinany/.env`, puis redémarrez l'API. Vérifiez aussi les variables définies dans votre IDE. |
| Accueil visible, données absentes | Testez Swagger et `/configuration/facebook`. Vérifiez le suffixe `/vinany` de `VITE_APP_API_URL`, puis redémarrez Vite. |
| Modèles présents, aucune observation | Vérifiez si l'entraînement a utilisé le CSV seul. La recommandation exploite les deux tables de publications. |

## Sécurité locale

Le fichier `Vinany/.env` est exclu de Git. Partagez uniquement le modèle `.env.example`. Ne placez aucun secret dans les variables `VITE_*`, accessibles au navigateur. L'API accepte toutes les origines et ne contrôle pas les accès. Le jeton de page est masqué à la lecture mais stocké en clair dans PostgreSQL.

Les [consignes de contribution](AGENTS.md) détaillent les contrôles navigateur, les limites connues et les points de sécurité. Gardez l'API en local tant que les accès ne sont pas protégés.

## Auteur du projet

RANDRIAMBAHOAKA Harena Finaritra (ETU3611), ITU, stage chez Akademia Fanamby d'août à décembre 2026.
