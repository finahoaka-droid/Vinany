# Projet Vinany

Vinany est un prototype destiné aux community managers qui préparent une publication Facebook. À partir de l'historique d'une page, l'application estime les tranches de réactions, de commentaires et de vues d'un brouillon. Elle peut aussi rechercher des profils de publications adaptés à un objectif ou proposer des changements au brouillon. Elle ne publie rien sur Facebook.

L'accès demande un compte Vinany, indépendant du compte Facebook. Chaque compte rattache ses pages Facebook et choisit la page active. Les publications, les modèles, les fichiers et les tâches sont séparés par compte et par page. Deux comptes peuvent suivre la même page sans rien partager.

## Démarrage rapide

Si la base `vinany` est déjà prête, passez directement au [backend](#configuration-du-backend). Pour une première installation, consultez la [création de la base](#nouvelle-base-postgresql).

| Service | Adresse locale | Contrôle |
| --- | --- | --- |
| Interface | [Accueil](http://localhost:5173/) | La présentation, l'inscription et la connexion sont visibles. |
| API | [Jeton CSRF](http://127.0.0.1:9000/vinany/auth/csrf) | Une réponse JSON avec `enTete` et `jeton`. |
| PostgreSQL | `localhost:5432/vinany` | La création d'un compte aboutit. |

## Architecture du projet

```mermaid
flowchart LR
    UI[Vue 3 et TypeScript] -->|HTTP| API[Spring Boot]
    API -->|Collecte| Meta[Facebook Graph API]
    Meta -->|Publications et mesures| Enc[Encodage Java]
    Enc --> DB[(PostgreSQL)]
    DB -->|Historique encodé de la page| CSV[CSV chronologique]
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
| [Vinany/output](Vinany/output/) | Un dossier par page rattachée, avec les traces de collecte et le fichier d'entraînement, ignorés par Git. Les CSV placés à la racine datent d'avant la séparation par page et ne sont plus lus. |
| [Vinany/config/column-visibility.json](Vinany/config/column-visibility.json) | Colonnes visibles dans les listes et les fiches. Le serveur relit ce fichier et peut le modifier. |

## Installation locale

Prévoyez un JDK 21, PostgreSQL avec `psql`, Node.js `^20.19.0 || >=22.12.0` et npm. Le dépôt inclut Maven Wrapper 3.9.9. Les commandes ci-dessous partent de la racine du dépôt sous macOS ou Linux. Sur macOS, `export JAVA_HOME=$(/usr/libexec/java_home -v 21)` sélectionne le JDK 21.

### Nouvelle base PostgreSQL

Cette étape concerne uniquement une installation neuve. [create.sql](create.sql) contient la création de la base et des quatre premières tables, sans changement automatique de connexion. Les scripts [01](Vinany/sql/01_comptes_et_pages.sql) et [02](Vinany/sql/02_executions_et_liens.sql) ajoutent les comptes, les pages et les exécutions. Le script [04](Vinany/sql/04_contraintes_et_bascule.sql) impose le rattachement de chaque ligne à une page et [05](Vinany/sql/05_fin_acces_donnees.sql) complète le diagnostic des jetons. Dans pgAdmin, exécutez la première instruction, reconnectez-vous à `vinany`, puis exécutez les instructions `CREATE TABLE` et les quatre scripts. Avec `psql`, depuis la racine du dépôt, utilisez les commandes suivantes.

```sh
export PGHOST=localhost PGPORT=5432 PGUSER=postgres
createdb vinany &&
sed -n '/^CREATE TABLE/,$p' create.sql | psql -X -v ON_ERROR_STOP=1 -1 -d vinany -f - &&
psql -X -v ON_ERROR_STOP=1 -d vinany -f Vinany/sql/01_comptes_et_pages.sql &&
psql -X -v ON_ERROR_STOP=1 -d vinany -f Vinany/sql/02_executions_et_liens.sql &&
psql -X -v ON_ERROR_STOP=1 -d vinany -f Vinany/sql/04_contraintes_et_bascule.sql &&
psql -X -v ON_ERROR_STOP=1 -d vinany -f Vinany/sql/05_fin_acces_donnees.sql
psql -X -d vinany -c '\dt'
```

| Table | Contenu |
|---|---|
| `donnees_facebook_brutes` | Publications collectées, avant encodage |
| `donnees_facebook_encoded` | Variables encodées et classes calculées |
| `modeles_classification_facebook` | Modèles Weka entraînés |
| `configuration_facebook` | Ancienne configuration unique, vidée par la [reprise du jeton](#clé-de-chiffrement-des-jetons) |
| `rattachement_page` et `acces_facebook` | Pages de chaque compte et jetons chiffrés |
| `execution` | Collectes et entraînements : état, progression et rapport |

Hibernate laisse le schéma intact (`ddl-auto: none`). Pour une ancienne installation, comparez le schéma existant aux [migrations](Vinany/sql/) avant d'appliquer les changements nécessaires.

Pour une base qui contient déjà des publications, sauvegardez-la, exécutez 01 et 02, puis [03](Vinany/sql/03_reprise_controlee.sql) avec le compte destinataire, et enfin [04](Vinany/sql/04_contraintes_et_bascule.sql), API arrêtée. L'en-tête de chaque script donne la commande. Sans 04, l'application fonctionne, mais deux comptes ne peuvent pas collecter la même page Facebook. Exécutez aussi [05](Vinany/sql/05_fin_acces_donnees.sql), sur toute base existante : sans lui, « Mes pages » ne répond plus.

### Configuration du backend

Depuis la racine, créez le fichier local une seule fois. Si `Vinany/.env` existe déjà, modifiez-le sans le remplacer.

```sh
cp -n Vinany/.env.example Vinany/.env
chmod 600 Vinany/.env
```

Renseignez `DB_PASSWORD` dans `Vinany/.env` et adaptez `DB_URL` et `DB_USERNAME` à votre poste. Le [modèle partagé](Vinany/.env.example) utilise `jdbc:postgresql://localhost:5432/vinany` et le rôle `postgres`. Le [fichier Spring](Vinany/src/main/resources/application.yml) charge le fichier local au démarrage. Les variables d'environnement du processus sont prioritaires.

Dans un premier terminal, lancez le backend depuis `Vinany/` pour utiliser les chemins attendus de `config/` et `output/`.

```sh
cd Vinany
sh ./mvnw -v
sh ./mvnw spring-boot:run
```

Vérifiez que Maven utilise Java 21. Sous Windows, utilisez `Copy-Item Vinany\.env.example Vinany\.env` si le fichier est absent, puis `.\mvnw.cmd spring-boot:run` depuis `Vinany/`. Gardez ce terminal ouvert.

### Démarrage du frontend

Dans un second terminal, depuis la racine du dépôt, installez puis lancez l'interface. Vite transmet les appels `/vinany` à l'API, ce qui permet au navigateur d'envoyer le cookie de session.

```sh
cd VinanyWebapp
npm ci
npm run serve -- --strictPort
```

Ouvrez [Vinany](http://localhost:5173/). `npm run dev` reformate les sources avant de démarrer. `npm run serve` lance Vite directement. Arrêtez les deux serveurs avec Ctrl+C dans leurs terminaux respectifs.

Si `VinanyWebapp/.env.local` contient une ancienne ligne `VITE_APP_API_URL=http://127.0.0.1:9000/vinany`, supprimez-la ou remplacez-la par `VITE_APP_API_URL=/vinany`. Avec une adresse complète, la connexion échoue. Si l'API écoute ailleurs, définissez `VINANY_API_ORIGIN`, par exemple `http://127.0.0.1:9001`, avant de lancer Vite.

### Comptes et mots de passe

Au premier démarrage, Vinany crée un compte prêt à l'emploi : identifiant `admin`, mot de passe `vinany`. Ce mot de passe est public et plus court que la règle habituelle : il convient à un pilote sur un seul poste. Le compte n'est créé que si l'API écoute en local, et son mot de passe se change dans « Mon compte ». Supprimé, il revient au démarrage suivant.

Chacun peut aussi créer son compte depuis l'accueil. L'identifiant compte 3 à 50 caractères (lettres sans accent, chiffres, point, tiret, tiret bas), le mot de passe 12 caractères au minimum. La session se ferme après 60 minutes d'inactivité.

En cas d'oubli, le responsable du pilote lance cette commande depuis `Vinany/`, sans arrêter l'API. Elle affiche une seule fois un mot de passe provisoire, à remplacer dès la connexion, et ferme les sessions ouvertes du compte.

```sh
sh ./mvnw -q spring-boot:run -Dspring-boot.run.arguments=--reinitialiser-mot-de-passe=identifiant
```

La même commande active un compte créé sans mot de passe par la reprise des données. Un compte désactivé volontairement le reste.

### Clé de chiffrement des jetons

Les jetons de page sont chiffrés avec une clé gardée dans `Vinany/.env`, jamais en base. Sans clé, Vinany démarre mais refuse d'enregistrer un jeton. Créez-la une seule fois, depuis `Vinany/`.

```sh
grep -q '^VINANY_TOKEN_KEYS=' .env || printf '\nVINANY_TOKEN_KEY_ID=cle1\nVINANY_TOKEN_KEYS=cle1:%s\n' "$(openssl rand -base64 32)" >> .env
```

Gardez une copie de la clé hors du dépôt et séparée des sauvegardes de la base. Si elle est perdue, il faut saisir à nouveau les jetons.

Une installation antérieure conserve encore son jeton en clair dans `configuration_facebook`. Cette commande le vérifie auprès de Meta, le chiffre pour la page du compte indiqué et efface l'ancienne valeur. Si Meta le refuse, rien ne change : enregistrez alors un nouveau jeton depuis la fiche de la page, ce qui efface aussi l'ancien.

```sh
sh ./mvnw -q spring-boot:run -Dspring-boot.run.arguments=--reprendre-jeton=identifiant
```

Pour changer de clé, ajoutez la nouvelle à `VINANY_TOKEN_KEYS` (séparées par une virgule), désignez-la dans `VINANY_TOKEN_KEY_ID`, puis lancez la même commande avec `--rechiffrer-jetons`. Retirez l'ancienne clé ensuite.

### Application Meta

Facultative. Elle permet d'ajouter une page sans copier de jeton. Sans elle, les boutons Facebook restent cachés et la saisie du jeton suffit.

1. Dans l'application Meta, ajoutez `http://localhost:5173/vinany/facebook/retour` aux URI de redirection OAuth valides.
2. Donnez un rôle dans l'application aux personnes du pilote. En mode développement, Meta refuse les autres.
3. Renseignez `META_APP_ID` et `META_APP_SECRET` dans `Vinany/.env`, puis redémarrez l'API. Ouvrez Vinany sur `localhost`, pas sur `127.0.0.1` : l'adresse de retour doit être la même que celle de la session.

`META_REDIRECT_URI` change l'adresse de retour. Hors de ce poste, elle doit être en HTTPS.

## Parcours métier

### Pages Facebook

[Mes pages](http://localhost:5173/pages) liste les pages du compte. Pour en ajouter une, choisissez « Continuer avec Facebook » si l'[application Meta](#application-meta) est configurée, ou saisissez son identifiant et son jeton. Facebook demande votre accord, puis vous confirmez dans Vinany les pages à enregistrer. Le serveur demande à Meta si le jeton est celui de cette page avant de le chiffrer. Deux comptes peuvent rattacher la même page, chacun avec son jeton, sans se voir.

La fiche d'une page montre les droits et les échéances de son jeton, si Meta les communique. Elle permet de le contrôler, le remplacer, le renouveler via Facebook ou l'oublier, et de donner un nom à la page. Un rappel s'affiche quatorze jours avant la première échéance. Un remplacement refusé par Meta conserve l'ancien jeton. Une page « Non enregistrée » n'a pas de jeton : son historique et ses modèles restent utilisables, et chaque collecte demande un jeton.

Supprimer une page efface son jeton, ses publications, ses modèles et ses fichiers pour ce compte, après saisie de son nom. Rien ne change sur Facebook ni dans les autres comptes. Supprimer le compte efface toutes ses pages. Les deux sont refusés pendant une tâche.

Le sélecteur de la barre de navigation change la page active et recharge l'écran. Le choix est propre à l'onglet.

### Collecte Facebook

1. Sur [Collecte](http://localhost:5173/collecte), vérifiez la page active. Avec un jeton enregistré, il suffit de choisir la période. Sinon, utilisez « Collecte immédiate » : saisissez l'identifiant et le jeton d'une page. Vinany crée la page dans votre compte si besoin, et oublie le jeton à la fin, sauf si « Enregistrer cette page » est coché. La page et son jeton sont fixés au lancement, même si vous changez de page ensuite.
2. Choisissez une période. Le serveur parcourt les résultats paginés de l’API Graph de Meta (v27.0), trie les publications et calcule les caractéristiques du texte, du média, de l'horaire et de la fréquence de publication. Il lit aussi les dates des 32 jours précédents, pour que le délai et les compteurs à 7 et 30 jours soient les mêmes sur une période courte ou longue.
3. Vérifiez les créations, mises à jour et avertissements. Par défaut, la collecte écarte les publications de moins de sept jours et celles dont les réactions ou les commentaires sont indisponibles. Les vues sont obligatoires pour les vidéos et les albums. Une mesure absente reste distincte de zéro.
4. Comparez les listes brutes et encodées. Les premières contiennent les caractéristiques extraites, les secondes leurs valeurs numériques. Le service retrouve chaque publication par `fb_post_id`, recalcule les classes sur l'historique et écrit les traces du lot ainsi que `features_facebook_encoded.csv` dans le dossier de la page.

Une page n'a qu'une tâche à la fois, collecte ou entraînement. Si l'API s'arrête pendant une tâche, celle-ci passe en erreur et rien n'est enregistré : relancez-la. Un jeton refusé par Meta en cours de route arrête aussi la collecte sans rien écrire.

La date de publication est enregistrée en UTC. Le jour et l'heure utilisés pour prédire sont calculés dans le fuseau `Indian/Antananarivo` par défaut.

### Entraînement Weka

Sur [Entraînement](http://localhost:5173/entrainement), lancez le calcul et consultez le rapport de chaque cible. Vinany utilise les publications encodées de la page active, par ordre chronologique. Sans publication, l'entraînement est refusé. Le calcul tourne en tâche de fond : vous pouvez quitter l'écran et y revenir pour lire l'avancement, puis le rapport. L'écran garde les vingt derniers entraînements de la page. Un seul calcul s'exécute à la fois sur le serveur, les autres pages attendent leur tour.

| Cible | Découpage |
| --- | --- |
| Réactions | `faible` jusqu'à la médiane incluse, `eleve` au-delà. |
| Commentaires | Même règle avec la médiane des publications ayant au moins un commentaire. |
| Vues | Seuils aux 33e et 66e centiles des mesures disponibles. Les seuils nuls ou identiques sont écartés. |

Weka compare un arbre J48 contraint et une forêt aléatoire sur cinq blocs chronologiques. Les seuils de chaque bloc sont calculés sur son passé. La validation croisée aléatoire sert de comparaison. Le verdict tient compte du volume, du gain sur la meilleure référence simple et de sa régularité.

**Un modèle enregistré peut être classé `NON_FIABLE` ou `INSUFFISANT`.** Chaque entraînement ajoute une version par cible entraînée. Le dernier rapport de la page, le modèle et son en-tête restent en base. Un modèle peut être renommé ou supprimé, mais seul l'entraînement en crée. Si une cible n'a pas assez de données, l'entraînement est « Partiel » et l'éventuel modèle précédent de cette cible reste utilisé.

### Prédiction et recommandations

- [Prédiction](http://localhost:5173/simulation) transforme le brouillon en caractéristiques et utilise le dernier modèle de la page pour chaque cible. « Versions des modèles » permet d'en choisir un autre, séparément pour les réactions, les commentaires et les vues. Changer de page remet les trois choix sur « Dernier ». Le résultat indique la classe, sa probabilité, le verdict et la version utilisée. Les modèles de réactions et de commentaires sont requis. En l'absence du modèle de vues, la classe reste inconnue.
- [Recommander](http://localhost:5173/recommandation) compte les publications qui ont atteint les classes demandées. À partir de cinq correspondances, le service classe les profils observés dédupliqués et en retourne au plus trois. Le score conjoint est la moyenne géométrique des probabilités des objectifs retenus. Le calcul reprend les modèles affichés avec les objectifs et classe les publications avec leurs tranches, même si un entraînement a eu lieu entre-temps.
- Le mode Suggérer compare un brouillon aux profils de référence et évalue les modifications une par une, puis ensemble pour les changements jugés utiles. Un gain estimé ne garantit pas un gain réel.

## Repères API

Les chemins suivants sont relatifs à `http://127.0.0.1:9000/vinany`. Toutes les routes demandent une session, sauf `/auth/csrf`, `/auth/inscription`, `/auth/connexion` et le retour de Meta, `/facebook/retour`. Une fois connecté dans l'interface, consultez [Swagger UI](http://localhost:5173/vinany/swagger-ui/index.html) sur la même origine. Swagger n'envoie pas le jeton CSRF : ses essais d'écriture sont refusés. Plusieurs appels métier répondent HTTP 200 même en cas d'échec. Vérifiez `erreur`, `erreurApi` et les verdicts par cible.

| Fonction | Requêtes principales |
| --- | --- |
| Compte | `GET /auth/csrf`, `POST /auth/inscription`, `POST /auth/connexion`, `GET /auth/moi`, `POST /auth/mot-de-passe`, `POST /auth/deconnexion`, `DELETE /auth/moi` |
| Pages | `GET` et `POST /pages`, `GET`, `PATCH` et `DELETE /pages/{id}`, `PUT /pages/{id}/active`, `PUT` et `DELETE /pages/{id}/acces`, `POST /pages/{id}/verifier` |
| Ajout via Facebook | `GET /facebook/disponibilite`, `POST /facebook/autorisation`, `GET /facebook/retour` (appelée par Meta), `GET` et `DELETE /facebook/choix/{ref}`, `POST /facebook/choix/{ref}/confirmer` |
| Page active | `GET /configuration/facebook`, `GET /collecte/test-connexion`. `PUT /configuration/facebook` est retiré (410). |
| Collecte immédiate | `POST /collecte/rapide` avec `pageId`, `accessToken`, `since`, `until` et `enregistrer`. Réponse 202 avec `rattachementId` et `executionId`. |
| Collecte | `POST /collecte/lancer-async` avec `since` et `until` au format `AAAA-MM-JJ`, puis `GET /collecte/progression`. Variante synchrone `POST /collecte/lancer`. |
| Entraînement | `POST /entrainement/lancer-async` (réponse 202), puis `GET /entrainement/progression`. Variante synchrone `POST /entrainement/lancer`. Rapports : `GET /entrainement/dernier-resultat` et `GET /entrainement/historique`. |
| Versions | `GET /modelesclassificationfacebooks/versions` |
| Simulation | `POST /simulation/predire` ou `POST /simulation/simuler`, avec `modelesParCible` facultatif : `{"reactions_classe": 42}` |
| Objectifs | `GET /recommandation/objectifs`, ou `GET /recommandation/classes` et `GET /recommandation/classes/descriptions` |
| Colonnes | `GET`, `PUT` et `DELETE /api/config/columns/{entite}/{vue}`, propres au compte |
| Conseils | `POST /recommandation/recommander`, `POST /recommandation/suggerer` avec `brouillon` pour le second mode |

Les écrans `/donneesFacebookBrutes`, `/donneesFacebookEncodeds` et `/modelesClassificationFacebooks` utilisent les mêmes chemins en minuscules côté API. Chaque ressource propose liste, détail, création, modification, suppression, recherche (`POST /search`) et export de la liste transmise (`POST /export/csv`), limités à la page active. Pour les modèles, la création est retirée (410) et la modification ne change que le nom.

Une écriture doit porter l'en-tête `X-CSRF-TOKEN`. Les refus donnent un code dans `errors.code` : `MODELE_INTROUVABLE` (404), `MODELE_AUTRE_CIBLE`, `MODELE_INCOMPATIBLE` ou `MODELE_INUTILISABLE` (422), `SESSION_REQUISE` (401), `CSRF_INVALIDE`, `MOT_DE_PASSE_A_CHANGER` ou `DONNEES_INDISPONIBLES` (403).

Les routes métier lisent la page dans l'en-tête `X-Vinany-Rattachement`, facultatif si le compte n'a qu'une page. La page d'un autre compte et une page inconnue donnent la même réponse, `PAGE_INTROUVABLE` (404). Les autres refus sont `PAGE_REQUISE`, `JETON_REQUIS` et `PERIODE_INVALIDE` (422), et `TACHE_EN_COURS` (409).

### Session en ligne de commande

```sh
API=http://127.0.0.1:9000/vinany
SESSION=$(mktemp)
jeton() { curl -sS -b "$SESSION" -c "$SESSION" "$API/auth/csrf" | sed -E 's/.*"jeton":"([^"]+)".*/\1/'; }
printf 'Mot de passe : '; read -rs MDP; echo
CSRF=$(jeton)
printf '{"identifiant":"%s","motDePasse":"%s"}' identifiant "$MDP" |
  curl -sS -b "$SESSION" -c "$SESSION" "$API/auth/connexion" \
    -H "X-CSRF-TOKEN: $CSRF" -H 'Content-Type: application/json' -d @-
```

Supprimez le fichier `$SESSION` à la fin des essais.

### Exemple de prédiction

Après l'entraînement, cette requête simule une photo publiée le lundi à midi. Dans la réponse, comparez `reactions.classePredite`, `reactions.probabilite` et `reactions.fiabilite`. Une probabilité élevée pour cette photo peut coexister avec un verdict global `NON_FIABLE`.

```sh
curl -sS -b "$SESSION" "$API/simulation/predire" \
  -H "X-CSRF-TOKEN: $(jeton)" \
  -H 'Content-Type: application/json' \
  -d '{"typePost":"photo","jourSemaine":"lundi","heurePublication":12}'
```

## Tests et compilation

Utilisez une base de test et les paramètres précédents. Depuis `Vinany/`, `sh ./mvnw test` exécute les tests et `sh ./mvnw package` produit le JAR avec les tests. Depuis `VinanyWebapp/`, `npm run test:unit -- --run` lance Vitest une fois et `npm run build` contrôle les types et produit `dist/`.

Les tests de comptes et de pages écrivent en base. Meta y est remplacé par un serveur local, défini par `META_GRAPH_URL`, qui n'accepte que l'adresse officielle ou ce poste. Ils sont ignorés tant que `DB_TEST_URL` n'est pas défini, et refusent une base dont le nom ne contient pas `test`. Créez-la avec `create.sql` (à partir des `CREATE TABLE`), puis les scripts 01, 02, 04 et 05.

```sh
DB_TEST_URL=jdbc:postgresql://localhost:5432/vinany_test sh ./mvnw test
```

Pour éviter d'écraser le CSV suivi par Git, définissez `CSV_OUTPUT_DIR` sur un répertoire de travail avant de lancer le backend. Les traces et le fichier d'entraînement y seront écrits, dans un dossier par page.

## Diagnostic local

| Symptôme | Vérification |
| --- | --- |
| Connexion PostgreSQL refusée | Contrôlez le port, le rôle et la base dans `Vinany/.env`, puis redémarrez l'API. Vérifiez aussi les variables définies dans votre IDE. |
| « Le serveur Vinany ne répond pas » | Vérifiez que l'API est démarrée dans sa version actuelle, que `VITE_APP_API_URL` est absent ou vaut `/vinany`, puis redémarrez Vite. |
| Connexion réussie, écrans de données fermés | Le compte n'a pas encore de page. Lancez une première [collecte](#collecte-facebook) ou ajoutez une page. |
| « Aucune clé de chiffrement n'est configurée » | Créez la [clé](#clé-de-chiffrement-des-jetons), puis redémarrez l'API. |
| Démarrage arrêté sur `VINANY_TOKEN_KEYS` | La clé doit suivre le format `identifiant:clé` avec 32 octets en Base64, et l'identifiant actif doit y figurer. |
| Facebook refuse l'adresse de retour | Elle doit figurer telle quelle dans les URI de redirection de l'[application Meta](#application-meta). |
| « Cette autorisation Facebook a expiré » | Recommencez depuis « Mes pages », dans le même navigateur et en moins de dix minutes. |
| Listes vides | Vérifiez la page active dans la barre de navigation. Chaque page a ses propres publications et modèles. |
| « Une collecte ou un entraînement est déjà en cours » | Attendez la fin de la collecte ou de l'entraînement. Après un arrêt brutal de l'API, la page se libère au bout de deux minutes. |

## Sécurité locale

Le fichier `Vinany/.env` est exclu de Git. Partagez uniquement le modèle `.env.example`. Ne placez aucun secret dans les variables `VITE_*`, accessibles au navigateur. Les mots de passe des comptes sont conservés sous forme d'empreinte Argon2id. Une page web d'une autre origine ne peut pas lire l'API. Les jetons de page sont chiffrés (AES-256-GCM) et ne sont jamais renvoyés par l'API. Une installation antérieure garde le sien en clair jusqu'à la [reprise du jeton](#clé-de-chiffrement-des-jetons). Ses anciennes sauvegardes le contiennent aussi.

Les [consignes de contribution](AGENTS.md) détaillent les contrôles navigateur, les limites connues et les points de sécurité. Gardez l'API en local : les échanges se font en HTTP.

## Auteur du projet

RANDRIAMBAHOAKA Harena Finaritra (ETU3611), ITU, stage chez Akademia Fanamby d'août à décembre 2026.
