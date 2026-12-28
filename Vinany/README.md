# Vinany

Application Spring Boot qui collecte les publications d'une page Facebook via
l'API Graph, calcule leurs caractéristiques, les encode en variables
numériques prêtes pour la régression et les enregistre dans PostgreSQL. Une API
REST permet ensuite de consulter, rechercher et exporter les données brutes et
encodées.

## Pré-requis

- JDK 21 ;
- PostgreSQL, accessible par défaut sur `localhost:5433`, avec une base `facebook` ;
- un token Facebook Graph API ayant accès aux publications et aux insights de la page.

Les identifiants ne sont pas dans le code. `application.yml` les lit dans des
variables d'environnement, listées dans `.env.example` :

| Variable | Rôle | Défaut |
|---|---|---|
| `DB_URL` | URL JDBC | `jdbc:postgresql://localhost:5433/facebook` |
| `DB_USERNAME` | Utilisateur PostgreSQL | `postgres` |
| `DB_PASSWORD` | Mot de passe PostgreSQL | aucun (obligatoire) |
| `FACEBOOK_ACCESS_TOKEN` | Token Graph API (facultatif, voir ci-dessous) | vide |
| `FACEBOOK_PAGE_ID` | Identifiant de la page (facultatif, voir ci-dessous) | vide |
| `SUIVI_ACTIF` | Relevé automatique des publications récentes, toutes les 15 minutes | `true` |

### Page Facebook et token

L'identifiant de la page et son token se saisissent dans l'interface, en haut de
la page **Collecte** (bloc « Page Facebook et token »). Vinany vérifie le token
auprès de Meta avant de l'enregistrer : il doit s'agir du **token de la Page**
dont on donne l'identifiant, pas du token utilisateur. La configuration est
stockée dans la table `configuration_facebook` ; l'API ne renvoie jamais le
token en entier, seulement un aperçu masqué.

Pour changer de page ou renouveler un token expiré, il suffit de saisir les
nouvelles valeurs dans ce même bloc : aucun fichier ni aucune ligne de code à
modifier.

Tant que rien n'a été saisi dans l'interface, Vinany utilise les variables
`FACEBOOK_ACCESS_TOKEN` et `FACEBOOK_PAGE_ID` si elles sont définies.

Dans `application.yml`, ces deux propriétés doivent avoir une valeur par défaut
vide pour que l'application démarre sans elles :

```yaml
facebook:
  access-token: ${FACEBOOK_ACCESS_TOKEN:}
  page-id: ${FACEBOOK_PAGE_ID:}
```

## Installation de la base

```sh
createdb -p 5433 -U postgres facebook
psql -h localhost -p 5433 -U postgres -d facebook -f sql/schema.sql
```

Le schéma n'est pas généré par Hibernate (`ddl-auto: none`) : `sql/schema.sql`
crée les tables `donnees_facebook_brutes` et `donnees_facebook_encoded`.

Pour la saisie de la page et du token depuis l'interface, créer aussi la table
`configuration_facebook` :

```sh
psql -h localhost -p 5433 -U postgres -d facebook -f sql/migration_2026-12-27_configuration_facebook.sql
psql -h localhost -p 5433 -U postgres -d facebook -f sql/migration_2026-12-28_texte_reel_sponsorisee.sql
psql -h localhost -p 5433 -U postgres -d facebook -f sql/migration_2026-12-28_premieres_heures.sql
```

## Lancement — Linux/macOS

```sh
export DB_PASSWORD='...'
./mvnw spring-boot:run
```

## Lancement — Windows PowerShell

```powershell
$env:DB_PASSWORD = "..."
.\mvnw.cmd spring-boot:run
```

L'application écoute sur `http://localhost:9000/vinany`. La racine
redirige vers Swagger UI (`/swagger-ui/index.html`).

## Utilisation

Vérifier d'abord que le token est valide :

```sh
curl http://localhost:9000/vinany/collecte/test-connexion
```

Lancer la collecte sur une période :

```sh
curl -X POST http://localhost:9000/vinany/collecte/lancer \
  -H "Content-Type: application/json" \
  -d '{"since": "2024-10-01", "until": "2026-07-14"}'
```

Réponse :

```json
{
  "nbPublicationsCollectees": 101,
  "nbLignesBrutes": 101,
  "nbLignesEncoded": 101,
  "cheminCsvTrace": ".../output/trace_collecte_2024-10-01_2026-07-14_20261014_182542.csv",
  "since": "2024-10-01",
  "until": "2026-07-14",
  "message": "Collecte terminée avec succès.",
  "erreurApi": null
}
```

Si l'API Facebook renvoie une erreur (token expiré, par exemple), la base n'est
pas modifiée et le détail est renvoyé dans `erreurApi`. Si la période ne
contient aucune publication, la réponse l'indique et la base reste intacte.

### Consultation des données

| Ressource | Table |
|---|---|
| `/donneesfacebookbrutes` | `donnees_facebook_brutes` |
| `/donneesfacebookencodeds` | `donnees_facebook_encoded` |

| Méthode | Sous-route | Description |
|---|---|---|
| GET | `/` | Liste paginée |
| POST | `/search` | Recherche multicritères (filtres, intervalles) |
| GET | `/{id}` | Détail |
| POST | `/export/csv` | Export CSV |
| POST / PUT / DELETE | `/`, `/{id}` | Création, modification, suppression |

La route `/api/config/columns/{entity}/{componentType}` (GET/PUT) gère la
visibilité des colonnes côté interface (`config/column-visibility.json`).

## Données produites

**Données brutes** (`donnees_facebook_brutes`) :

- contenu : longueur du message, nombre de hashtags et de tags, lien externe, emoji, question ;
- média : type de post (`texte`, `photo`, `album`, `video`, `lien`, `evenement`), ratio d'image, nombre de photos d'un album, durée et longueur du titre d'une vidéo ;
- temps : jour de la semaine, heure, jours depuis le dernier post, nombre de posts sur 7 et 30 jours ;
- métriques : vues, réactions, commentaires.

**Données encodées** (`donnees_facebook_encoded`) :

- booléens convertis en 0/1 ;
- variables catégorielles en one-hot, avec une modalité de référence omise pour éviter la colinéarité (`texte` pour le type de post, `dimanche` pour le jour) ;
- ratio d'image converti en `log(largeur / hauteur)`, valeur 0 si absent.

Chaque collecte génère aussi un CSV horodaté dans `output/`
(`trace_collecte_<since>_<until>_<horodatage>.csv`) qui contient les deux jeux
de données, pour audit.

## Amélioration des modèles

Les classes, les variables et les verdicts sont décrits dans `docs/amelioration-modeles` :

- [Calcul des classes et fiabilité](../docs/amelioration-modeles/calcul-des-classes-et-fiabilite.md) ;
- [Variables de texte et de publicité](../docs/amelioration-modeles/variables-texte-et-publicite.md) ;
- [API d'entraînement et de prédiction](../docs/amelioration-modeles/api-entrainement-et-prediction.md) ;
- [Estimation après publication](../docs/amelioration-modeles/estimation-apres-publication.md) ;
- [Changements et mise à niveau](../docs/amelioration-modeles/changements-et-mise-a-niveau.md).

## Règles de collecte et limites

- **Mise à jour** : une publication déjà connue (même `fb_post_id`) est mise à jour, les autres sont ajoutées. L'historique est conservé. Les classes sont ensuite recalculées sur toutes les publications.
- **Vues** : `post_media_view` est conservée pour tous les types de posts. Elle vaut `NULL` quand l'API ne la renvoie pas, ce qui arrive pour des vidéos d'avant 2025. La publication est conservée pour les réactions et les commentaires.
- **Indicateurs temporels** : « jours depuis le dernier post » et les nombres de posts sur 7 et 30 jours sont calculés sur la période collectée uniquement. Les premiers posts d'une période n'ont donc pas d'historique avant `since`, et le premier post n'a pas de valeur pour « jours depuis le dernier post ».
- **Métriques indisponibles** : une mesure absente n'est jamais remplacée par 0. Un post dont les réactions ou les commentaires ne peuvent pas être lus est ignoré, avec un avertissement dans la réponse de la collecte. Des vues absentes restent `NULL`, quel que soit le type de post. Une ligne dont une mesure est `NULL` reçoit la classe `non_applicable` pour cette cible : elle n'entre ni dans le calcul des seuils ni dans l'entraînement.
- **Fuseau horaire** : le jour et l'heure de publication sont calculés dans le fuseau `app.collecte.fuseau-horaire` (par défaut `Indian/Antananarivo`, UTC+3), pas en UTC. L'heure saisie à la simulation est donc une heure locale. `date_publication` reste en UTC.
- **Temps de collecte** : chaque post déclenche plusieurs appels à l'API (insights, commentaires, vidéo). Une longue période prend du temps (environ une seconde par publication).
- **Sécurité** : l'API REST n'est pas authentifiée et le CORS est ouvert. Elle est prévue pour un usage local.

## Structure du projet

```
src/main/java/org/example/Vinany/
├── config/          Configuration web (CORS, redirection Swagger)
├── controllers/     Endpoints REST (collecte, consultation, colonnes)
├── dto/             Requête et résultat de la collecte
├── exception/       Gestion centralisée des erreurs
├── models/          Entités JPA et DTO de recherche
├── repositories/    Accès aux données (Spring Data JPA)
├── services/        Graph API, encodage, orchestration de la collecte
├── specification/   Critères de recherche dynamiques
└── utils/           Export CSV, conversions, utilitaires
sql/schema.sql       Schéma PostgreSQL
config/              Visibilité des colonnes
output/              CSV de trace générés (non versionné)
```
