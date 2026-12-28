# Vinany
 
Vinany est un prototype qui aide les community managers à anticiper les
performances de leurs publications Facebook. Il collecte les publications d'une
page avec l'API Graph de Meta, entraîne des modèles de classification avec Weka,
puis prédit la tranche de réactions, de commentaires et de vues d'une
publication avant sa mise en ligne. Il recommande aussi les caractéristiques des
publications qui ont le mieux marché et propose des améliorations pour un
brouillon.
 
Projet réalisé pendant un stage chez Akademia Fanamby (août à décembre 2026).
 
## Fonctionnalités
 
| Page | Ce qu'elle fait |
|---|---|
| Collecte | Connecte la page Facebook (identifiant et token de Page, vérifiés auprès de Meta), collecte les publications sur une période, les encode et les enregistre dans PostgreSQL et dans deux fichiers CSV |
| Entraînement | Entraîne un modèle par cible (réactions, commentaires, vues), choisit le meilleur algorithme, le compare à une référence naïve, le mesure sur les trois derniers mois et indique s'il est fiable, à confirmer ou non fiable |
| Prédiction | Prédit la tranche de chaque cible pour une publication décrite dans un formulaire, à partir de son texte et de son format, avec la probabilité et le niveau de confiance |
| Recommandation | Mode « Recommander » : profils des publications qui atteignent les classes visées. Mode « Suggérer » : améliorations proposées pour un brouillon |
| Suivi | Publications des 30 derniers jours : estimation avant publication, à 3 h et à 24 h, puis comparaison au résultat réel |
| Données | Listes des données brutes, des données encodées et des modèles, avec filtres, pagination et export CSV |
 
## Technologies
 
| Partie | Technologies |
|---|---|
| Backend | Java 21 ou plus, Spring Boot 3.3.6, Spring Data JPA, Weka 3.8.6 (J48, Random Forest), springdoc-openapi |
| Frontend | Vue 3, TypeScript, Vite, Tailwind CSS, vue-i18n, Axios |
| Base de données | PostgreSQL |
| Source des données | API Graph de Meta (v21.0) |
 
## Structure du dépôt
 
```
Vinany/          API REST Spring Boot (collecte, entraînement, prédiction, recommandation)
  sql/           migrations de la base
VinanyWebapp/    interface Vue 3
create.sql       création de la base et des tables
docs/            documentation des évolutions
```
 
## Prérequis
 
- JDK 21 ou plus récent ;
- Node.js 20.19 ou plus récent ;
- PostgreSQL ;
- une page Facebook dont vous êtes administrateur, et une application Meta
  pour obtenir son token (voir « Obtenir le token de la Page »).
 
## Installation
 
### 1. Base de données
 
Créer la base `vinany` et ses tables avec `create.sql` (par exemple depuis
pgAdmin : exécuter `CREATE DATABASE vinany;`, puis se connecter à la base
`vinany` et exécuter les `CREATE TABLE`).
 
Sur une base déjà installée, exécuter à la place les migrations de `Vinany/sql/`,
dans l'ordre des dates. Les deux dernières sont, dans cet ordre,
`migration_2026-12-28_texte_reel_sponsorisee.sql` et
`migration_2026-12-28_premieres_heures.sql`.

Le schéma n'est pas généré par Hibernate (`ddl-auto: none`). Les tables sont :
 
| Table | Contenu |
|---|---|
| `donnees_facebook_brutes` | Publications collectées, avant encodage |
| `donnees_facebook_encoded` | Variables encodées et classes calculées |
| `modeles_classification_facebook` | Modèles Weka entraînés |
| `configuration_facebook` | Page connectée et token de Page |
 
### 2. Backend

`Vinany/src/main/resources/application.yml` est versionné et ne contient aucun
secret. Le mot de passe de la base, propre à chaque poste, se met dans un
fichier `Vinany/.env` qui n'est jamais envoyé sur GitHub :

```sh
cp Vinany/.env.example Vinany/.env      # Windows : copy Vinany\.env.example Vinany\.env
```

Puis remplir `Vinany/.env` :

```properties
DB_URL=jdbc:postgresql://localhost:5433/vinany
DB_USERNAME=postgres
DB_PASSWORD=votre_mot_de_passe
```

Ces valeurs peuvent aussi être données en variables d'environnement. Le token
Facebook ne se met ni dans ce fichier ni dans le code : il se saisit dans
l'interface.

Lancer l'API :
 
```sh
cd Vinany
./mvnw spring-boot:run          # Linux, macOS
.\mvnw.cmd spring-boot:run      # Windows
```
 
L'API écoute sur `http://localhost:9000/vinany`. La documentation Swagger est
sur `http://localhost:9000/vinany/swagger-ui/index.html`.
 
### 3. Frontend
 
```sh
cd VinanyWebapp
npm install
npm run serve
```
 
L'interface est sur `http://localhost:5173`. Elle appelle l'API sur
`http://localhost:9000/vinany` ; pour une autre adresse, définir
`VITE_APP_API_URL` dans un fichier `VinanyWebapp/.env`.
 
## Première utilisation
 
1. **Obtenir le token de la Page.** Suivre le tutoriel « Obtenir un token de
   Page avec l'API Graph de Meta » : il donne l'identifiant de la Page (`id`)
   et son token (`access_token`).
2. **Connecter la page.** Dans la page **Collecte**, bloc « Page Facebook et
   token », coller l'identifiant et le token, puis cliquer sur **Vérifier et
   enregistrer**. Vinany vérifie auprès de Meta qu'il s'agit bien du token de
   cette Page, puis affiche son nom.
3. **Collecter.** Choisir une période et cliquer sur **Commencer la collecte**.
4. **Entraîner.** Dans la page **Entraînement**, lancer l'entraînement.
5. **Prédire, recommander, suggérer** depuis les pages correspondantes.
 
Pour renouveler un token expiré ou changer de page, il suffit de saisir les
nouvelles valeurs dans le même bloc de la page Collecte.
 
Les classes faible, moyen et élevé situent une publication par rapport au niveau
récent de la page. La documentation des modèles est dans `docs/amelioration-modeles` :

- [Changements et mise à niveau](docs/amelioration-modeles/changements-et-mise-a-niveau.md)
- [Calcul des classes et fiabilité](docs/amelioration-modeles/calcul-des-classes-et-fiabilite.md)
- [Variables de texte et de publicité](docs/amelioration-modeles/variables-texte-et-publicite.md)
- [API d'entraînement et de prédiction](docs/amelioration-modeles/api-entrainement-et-prediction.md)
- [Estimation après publication](docs/amelioration-modeles/estimation-apres-publication.md)

## Principales routes de l'API
 
| Méthode | Route | Rôle |
|---|---|---|
| GET | `/configuration/facebook` | Page connectée (token masqué) |
| PUT | `/configuration/facebook` | Vérifie puis enregistre l'identifiant et le token de la Page |
| GET | `/collecte/test-connexion` | Teste la connexion à l'API Graph |
| POST | `/collecte/lancer-async` | Lance la collecte en tâche de fond |
| GET | `/collecte/progression` | Progression de la collecte |
| POST | `/entrainement/lancer` | Entraîne les modèles |
| GET | `/entrainement/dernier-resultat` | Résultat du dernier entraînement |
| GET | `/suivi/publications` | Estimations et résultats des publications récentes |
| POST | `/suivi/releve` | Relève les publications récentes en tâche de fond |
| POST | `/simulation/predire` | Prédit les tranches d'une publication |
| POST | `/recommandation/recommander` | Profils des publications qui atteignent les classes visées |
| POST | `/recommandation/suggerer` | Suggestions d'amélioration pour un brouillon |
 
Les listes de données (`/donneesfacebookbrutes`, `/donneesfacebookencodeds`,
`/modelesclassificationfacebooks`) proposent aussi la recherche et l'export CSV.
 
## Sécurité
 
- Le token n'est jamais écrit dans le code ni renvoyé en entier par l'API.
- `application.yml` ne contient aucun secret ; le mot de passe de la base est dans
  `Vinany/.env`, exclu du dépôt.
- Prototype prévu pour un usage local : l'API n'a pas d'authentification et le
  token est stocké sans chiffrement. Ces deux points sont à traiter avant toute
  mise en production.
 
## Auteur
 
RANDRIAMBAHOAKA Harena Finaritra (ETU3611), ITU, stage chez Akademia Fanamby.
 
