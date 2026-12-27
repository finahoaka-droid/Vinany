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

## Niveau récent et bornes

Le niveau d'une page change beaucoup d'un mois à l'autre. Les classes comparent donc chaque publication au niveau récent de la page, et non à tout l'historique.

- **Niveau** : médiane des 30 dernières publications parues au moins 7 jours plus tôt (`NiveauPage`). Le même calcul sert à l'entraînement et à la prédiction. Neuf variables `niveau_...` le transmettent aussi aux modèles.
- **Bornes** : tiers des écarts à ce niveau, convertis en valeurs entières (`BornesDynamiques`). Elles bougent à chaque collecte. Si une classe contient moins de 15 % des publications, Vinany passe à deux classes.
- **Vues** : Meta a changé cette mesure fin 2024. Les vues d'avant 2025 restent en base, mais elles sont écartées des bornes et de l'entraînement.
- **Test final** : les trois derniers mois (20 % des publications au plus) ne servent ni au choix du modèle, ni aux bornes, ni à l'entraînement (`PartageTemporel`). En dessous de 20 publications, il n'y a pas de test final. Ajuster les réglages d'après ce test lui ferait perdre sa valeur.
- **Anciens modèles** : ils restent utilisables avec leurs tranches fixes. Relancer l'entraînement pour obtenir les nouvelles bornes.

## Texte et diffusion

La collecte enregistre aussi le texte, le format reel et les vues payantes de chaque publication. Les modèles en tirent trois groupes de variables.

- **Mise en forme** (`StyleTexte`) : reel, absence de texte, nombre d'emojis, de retours à la ligne, de points d'exclamation et de chiffres, part de majuscules.
- **Textes proches** (`TextesProches`) : résultat des dix publications passées au texte le plus ressemblant, par rapport au niveau de la page à leur date. La comparaison porte sur des groupes de 3 à 5 lettres. Seules comptent les publications parues au moins 7 jours plus tôt.
- **Publicité** : une publication est sponsorisée si une partie de ses vues vient de la publicité. Dans un brouillon, l'utilisateur l'indique lui-même.

Une information non collectée reste inconnue, jamais lue comme 0. Après la migration, relancer une collecte sur tout l'historique, puis l'entraînement. Les anciens modèles restent utilisables sans ces variables.

## Verdict et confiance

Un modèle doit d'abord battre la règle simple dans la validation dans le temps, avec une marge à 95 % et de façon constante. Le test final tranche ensuite :

- `FIABLE` : l'écart avec la règle simple dépasse sa marge d'erreur sur le test final ;
- `A_CONFIRMER` : l'écart reste dans la marge d'erreur, faute d'assez de publications récentes ;
- `NON_FIABLE` : les règles ne sont pas remplies, ou le test final les contredit ;
- `INSUFFISANT` : moins de 60 publications.

Chaque prédiction reçoit aussi une confiance, élevée ou modérée. Elle est élevée quand sa probabilité atteint celle des 30 % de prédictions les plus nettes de la validation. Le taux de réussite observé à ce niveau est affiché. Si les prédictions nettes ne battaient pas la règle simple, aucune confiance n'est donnée.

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
