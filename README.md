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
| Entraînement | Entraîne un modèle par cible (réactions, commentaires, vues), choisit le meilleur algorithme, le compare à une référence naïve et indique s'il est fiable |
| Prédiction | Prédit la tranche de chaque cible pour une publication décrite dans un formulaire, avec un pourcentage de confiance |
| Recommandation | Mode « Recommander » : profils des publications qui atteignent les classes visées. Mode « Suggérer » : améliorations proposées pour un brouillon |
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
 
Le schéma n'est pas généré par Hibernate (`ddl-auto: none`). Les tables sont :
 
| Table | Contenu |
|---|---|
| `donnees_facebook_brutes` | Publications collectées, avant encodage |
| `donnees_facebook_encoded` | Variables encodées et classes calculées |
| `modeles_classification_facebook` | Modèles Weka entraînés |
| `configuration_facebook` | Page connectée et token de Page |
 
### 2. Backend
 
Le fichier `Vinany/src/main/resources/application.yml` n'est pas versionné, car
il contient les identifiants locaux. Le créer à partir de ce modèle :
 
```yaml
spring:
  application:
    name: vinany
  datasource:
    url: jdbc:postgresql://localhost:5433/vinany
    username: postgres
    password: votre_mot_de_passe
  jpa:
    database-platform: org.hibernate.dialect.PostgreSQLDialect
    hibernate:
      ddl-auto: none
  jackson:
    serialization:
      write-dates-as-timestamps: false
 
server:
  port: 9000
  servlet:
    context-path: /vinany
 
app:
  config:
    column-visibility:
      file: ${user.dir}/config/column-visibility.json
  collecte:
    csv-output-dir: ${user.dir}/output
    age-min-jours: 7
    fuseau-horaire: Indian/Antananarivo
  prediction:
    db-url: ${PREDICTION_DB_URL:jdbc:postgresql://localhost:5433/vinany}
    db-user: ${PREDICTION_DB_USER:postgres}
    db-password: ${PREDICTION_DB_PASSWORD:votre_mot_de_passe}
```
 
Le token Facebook n'a pas sa place dans ce fichier : il se saisit dans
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
| POST | `/simulation/predire` | Prédit les tranches d'une publication |
| POST | `/recommandation/recommander` | Profils des publications qui atteignent les classes visées |
| POST | `/recommandation/suggerer` | Suggestions d'amélioration pour un brouillon |
 
Les listes de données (`/donneesfacebookbrutes`, `/donneesfacebookencodeds`,
`/modelesclassificationfacebooks`) proposent aussi la recherche et l'export CSV.
 
## Sécurité
 
- Le token n'est jamais écrit dans le code ni renvoyé en entier par l'API.
- `application.yml` et les fichiers `.env` sont exclus du dépôt.
- Prototype prévu pour un usage local : l'API n'a pas d'authentification et le
  token est stocké sans chiffrement. Ces deux points sont à traiter avant toute
  mise en production.
 
## Auteur
 
RANDRIAMBAHOAKA Harena Finaritra (ETU3611), ITU, stage chez Akademia Fanamby.
 
