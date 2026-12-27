# API Vinany

Le backend Spring Boot collecte les publications Facebook, calcule leurs caractéristiques et les conserve dans PostgreSQL. Weka utilise l'historique pour entraîner des modèles de classification. L'API fournit les prédictions, les recommandations et les suggestions.

## Configuration locale

Suivez le [guide d'installation](../README.md#installation-locale) pour préparer PostgreSQL et le JDK 21. La base par défaut est `vinany` sur `localhost:5432`. Si elle existe déjà avec ses quatre tables, ne relancez pas le script de création.

Depuis ce dossier, copiez [.env.example](.env.example) vers `.env` si le fichier est absent, puis renseignez `DB_PASSWORD`. Adaptez `DB_URL` et `DB_USERNAME` si nécessaire. [application.yml](src/main/resources/application.yml) charge ces paramètres. Gardez le mot de passe dans le fichier local ignoré par Git.

## Démarrage du serveur

Depuis `Vinany/`, utilisez `sh ./mvnw spring-boot:run` sous macOS ou Linux, ou `.\mvnw.cmd spring-boot:run` sous Windows. Toutes les routes demandent une session, y compris Swagger UI. Le README racine décrit les [comptes](../README.md#comptes-et-mots-de-passe) et la commande de réinitialisation.

## Connexion Facebook

Créez d'abord la [clé de chiffrement](../README.md#clé-de-chiffrement-des-jetons). Dans [Mes pages](http://localhost:5173/pages), saisissez ensuite l'identifiant et le jeton de la page. Vinany vérifie auprès de Meta que le jeton appartient à cette page, puis le chiffre dans `acces_facebook`. L'API ne le renvoie jamais. Avec une [application Meta](../README.md#application-meta), l'ajout et la reconnexion se font aussi par le consentement Facebook. Les variables `FACEBOOK_ACCESS_TOKEN` et `FACEBOOK_PAGE_ID` ne sont plus lues.

`META_GRAPH_VERSION` choisit la version de l'API Graph, `v27.0` par défaut.

## Exemple de collecte

Ouvrez d'abord une [session en ligne de commande](../README.md#session-en-ligne-de-commande) dans le même terminal, puis vérifiez la connexion à Meta avec la page active. Si le compte a plusieurs pages, ajoutez `-H "X-Vinany-Rattachement: <id>"` à chaque appel, avec l'`id` lu dans `GET /pages`.

```sh
curl -b "$SESSION" "$API/collecte/test-connexion"
```

La requête suivante lance une collecte et écrit les résultats en base.

```sh
curl -b "$SESSION" -X POST "$API/collecte/lancer" \
  -H "X-CSRF-TOKEN: $(jeton)" \
  -H "Content-Type: application/json" \
  -d '{"since": "2024-10-01", "until": "2026-07-14"}'
```

Exemple de réponse partielle

```json
{
  "nbPublicationsCollectees": 101,
  "nbLignesBrutes": 101,
  "nbLignesEncoded": 101,
  "cheminCsvTrace": ".../output/<id de la page>/trace_collecte_2024-10-01_2026-07-14_20261014_182542.csv",
  "since": "2024-10-01",
  "until": "2026-07-14",
  "message": "Collecte terminée avec succès.",
  "erreurApi": null
}
```

Si l'API Facebook renvoie une erreur (token expiré, par exemple), la base n'est
pas modifiée et le détail est renvoyé dans `erreurApi`. Si la période ne
contient aucune publication, la réponse l'indique et la base reste intacte.

## Consultation des données

| Ressource | Table |
|---|---|
| `/donneesfacebookbrutes` | `donnees_facebook_brutes` |
| `/donneesfacebookencodeds` | `donnees_facebook_encoded` |
| `/modelesclassificationfacebooks` | `modeles_classification_facebook` |

| Méthode | Sous-route | Description |
|---|---|---|
| GET | `/` | Liste paginée |
| POST | `/search` | Recherche multicritères (filtres, intervalles) |
| GET | `/{id}` | Détail |
| POST | `/export/csv` | Export CSV |
| POST / PUT / DELETE | `/`, `/{id}` | Création, modification, suppression |

Toutes ces routes se limitent à la page active. Pour les modèles, la création est retirée (410) et la modification ne change que le nom : seul l'entraînement produit un modèle. `GET /modelesclassificationfacebooks/versions` liste les versions à proposer pour une prédiction.

La route `/api/config/columns/{entity}/{componentType}` (GET/PUT) gère la
visibilité des colonnes côté interface (`config/column-visibility.json`).

## Données produites

| Famille | Mesures ou caractéristiques |
| --- | --- |
| Texte | Longueur du message, hashtags, mentions, lien externe, emoji, question |
| Média | Type de publication, format de l'image, nombre de photos, durée et longueur du titre de la vidéo |
| Calendrier | Jour, heure, délai depuis la publication précédente, fréquence sur 7 et 30 jours |
| Résultats | Vues, réactions et commentaires |

L'encodage convertit les booléens en 0 ou 1. Les indicateurs de type et de jour prennent le texte et le dimanche comme références. Le format d'image devient `log(largeur / hauteur)` ou 0 si le format est absent.

La collecte écrit deux traces horodatées (`trace_collecte_*.csv` et `trace_encoded_*.csv`) et régénère `features_facebook_encoded.csv`. Chaque page a son dossier, `output/<id de la page>/`. La variable `CSV_OUTPUT_DIR` change le dossier racine. Les traces contiennent `fb_post_id` et l'identifiant Facebook de la page.

## Règles de collecte

- La collecte conserve l'historique et met à jour les publications déjà connues par `fb_post_id`. Les classes sont recalculées sur tout l'historique.
- Un post sans réactions mesurables ou sans décompte de commentaires est ignoré. Les vues sont obligatoires pour les vidéos et albums. Pour les autres formats, les vues manquantes restent à `NULL` et la classe `non_applicable` exclut cette ligne de l'entraînement pour cette cible.
- Le délai et les compteurs à 7 et 30 jours tiennent compte des publications des 32 jours qui précèdent la période, dont seules les dates sont lues. Si la page est restée silencieuse plus longtemps, le délai part de la dernière publication connue en base.
- Une seule tâche est active par page. L'état et le bilan sont conservés dans `execution`. Une tâche sans signe de vie depuis deux minutes est abandonnée et ne peut plus écrire.
- Le jour et l'heure sont calculés dans le fuseau `app.collecte.fuseau-horaire` (par défaut `Indian/Antananarivo`, UTC+3). La date `date_publication` reste en UTC.
- Chaque publication entraîne plusieurs appels à Meta. Pour les longues périodes, privilégiez la [collecte asynchrone](../README.md#repères-api). `POST /collecte/rapide` lance la même collecte avec un jeton saisi, sans l'enregistrer.

## Structure du projet

```
src/main/java/org/example/vinany/
├── config/          Sécurité, sessions, page active, commandes locales
├── controllers/     Endpoints REST (comptes, pages, collecte, consultation, colonnes)
├── dto/             Requête et résultat de la collecte
├── exception/       Gestion centralisée des erreurs
├── models/          Entités JPA et DTO de recherche
├── repositories/    Accès aux données (Spring Data JPA)
├── services/        Graph API, encodage, orchestration de la collecte
├── specification/   Critères de recherche dynamiques
└── utils/           Export CSV, conversions, utilitaires
../create.sql        Schéma PostgreSQL
config/              Colonnes visibles par défaut (lecture seule)
output/              Traces et CSV d’entraînement, en partie versionnés
```
