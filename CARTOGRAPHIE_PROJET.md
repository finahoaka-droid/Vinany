# FaceBookRegression — Cartographie Back / Front

Ce document te dit **où se trouve chaque fonctionnalité** dans le backend (Spring Boot) et dans le frontend (Vue 3).

> Le projet a été **généré par Genesis** (voir `genesis-context.json`). Ça explique pourquoi les 3 entités ont exactement la même structure de fichiers : une fois que tu as compris une entité, tu les as comprises toutes.

---

## 1. Vue d'ensemble

```
Navigateur (Vue 3, port 5173)
        │  axios  →  VITE_APP_API_URL = http://localhost:9000/face-book-regression
        ▼
Backend Spring Boot (port 9000, context-path /face-book-regression)
        │  JPA / Hibernate
        ▼
PostgreSQL, base « facebook »  (3 tables)
```

| Élément | Backend | Frontend |
|---|---|---|
| Dossier | `FaceBookRegression/` | `FaceBookRegressionWebapp/` |
| Techno | Spring Boot 3.3.6, Java 21, Maven | Vue 3, TypeScript, Vite |
| Libs clés | JPA, Lombok, springdoc (Swagger), Hibernate Validator | Pinia, vue-router, vue-i18n, axios, Tailwind 4 + DaisyUI |
| Port | 9000 | 5173 |
| Swagger | `http://localhost:9000/face-book-regression/swagger-ui/index.html` | — |

### Les 3 entités

| Entité (classe) | Table SQL | Rôle métier |
|---|---|---|
| `DonneesFacebookBrute` | `donnees_facebook_brutes` | Posts Facebook, données brutes (texte, booléens, catégories comme `typePost`, `jourSemaine`) |
| `DonneesFacebookEncoded` | `donnees_facebook_encoded` | Mêmes données **encodées** pour la régression : tout est `Double`, `typePost` devient 5 colonnes (`typePostPhoto`, `typePostAlbum`, …), `jourSemaine` devient 6 colonnes (`jourLundi` … `jourSamedi`) |
| `ModelesRegressionFacebook` | `modeles_regression_facebook` | Modèles de régression entraînés : nom, type, variable cible, `mse`, `r2`, date, et le modèle sérialisé (`modeleBinaire`, `byte[]`) |

> **Important :** le code actuel est uniquement du **CRUD** (créer / lire / modifier / supprimer / rechercher / exporter). Il n'y a **aucun code d'entraînement ni de prédiction**. Les modèles sont juste stockés en base. L'encodage brut → encoded et l'entraînement se font donc ailleurs (ou restent à écrire, voir section 8).

---

## 2. Structure du backend

Package racine : `FaceBookRegression/src/main/java/org/example/facebookregression/`

```
facebookregression/
├── FaceBookRegressionApplication.java   ← point d'entrée + config Swagger + @EnableScheduling
├── config/
│   └── WebConfig.java                   ← CORS ouvert à tous + redirection "/" vers Swagger + pagination en DTO
├── controllers/                         ← COUCHE HTTP : routes REST
│   ├── DonneesFacebookBruteController.java
│   ├── DonneesFacebookEncodedController.java
│   ├── ModelesRegressionFacebookController.java
│   └── ColumnVisibilityController.java  ← config des colonnes visibles (pas lié à une entité)
├── services/
│   ├── interfaces/                      ← contrats (DonneesFacebookBruteService, …)
│   ├── DefaultDonneesFacebookBruteService.java   ← logique métier + gestion d'erreurs
│   ├── DefaultDonneesFacebookEncodedService.java
│   ├── DefaultModelesRegressionFacebookService.java
│   └── DefaultColumnVisibilityService.java       ← lit/écrit config/column-visibility.json
├── repositories/                        ← accès BDD (Spring Data JPA, 1 par entité)
├── models/                              ← entités JPA (@Entity) = mapping des tables
│   └── dto/                             ← objets de recherche (…Search) pour les filtres
├── specification/                       ← construction des requêtes de filtre (critères JPA)
├── dto/RestResponse.java                ← enveloppe JSON de TOUTES les réponses
├── exception/                           ← exceptions + GlobalExceptionHandler
└── utils/                               ← WebUtils (tri, LIKE, intervalles), ExportUtils (CSV), …
```

Autres fichiers importants :

| Fichier | Rôle |
|---|---|
| `src/main/resources/application.yml` | Connexion BDD, port 9000, context-path, chemin du fichier de config des colonnes |
| `config/column-visibility.json` | Colonnes affichées par entité et par type de vue (`list` / `detail`) |
| `pom.xml` | Dépendances Maven |
| `src/test/…` | Un seul test vide généré (`FaceBookRegressionApplicationTests`) |

### Le chemin d'une requête (backend)

```
Requête HTTP
  → Controller      (valide le body, construit Pageable/Sort, formate la réponse)
  → Service         (try/catch, convertit les erreurs en exceptions métier)
  → Repository      (JpaRepository + JpaSpecificationExecutor)
  → PostgreSQL
```

Pour une **recherche**, le service appelle `XxxSpecification.filter(objetSearch)` qui transforme l'objet `XxxSearch` en critères SQL.

---

## 3. Structure du frontend

Racine : `FaceBookRegressionWebapp/src/`

```
src/
├── main.ts                 ← démarrage : pinia, router, i18n, FontAwesome
├── App.vue                 ← <router-view/> + écran de chargement (FreezeScreen)
├── router/
│   ├── index.ts            ← routeur + affichage du "freeze" à chaque navigation
│   ├── routes.ts           ← routes globales (home, settings, 404) + agrège celles des entités
│   └── entities/           ← 4 routes par entité (liste, détails, création, modification)
├── layouts/                ← MainLayout choisit SidebarLayout ou TopbarLayout
├── views/                  ← PAGES (une par route)
│   ├── HomeView.vue
│   ├── settings/SettingsView.vue        ← thème, langue, disposition
│   ├── error/NotFoundView.vue
│   └── <entité>/  ListView, DetailsView, CreateView, UpdateView
├── entities/               ← COMPOSANTS MÉTIER propres à chaque entité
│   └── <entité>/  List, Table, Grid, Row, Card, Details, Form
├── composables/            ← LOGIQUE réutilisable (use…)
│   ├── use<Entité>s.ts     ← CRUD + navigation + config colonnes de l'entité
│   └── useEntityTable, usePagination, useSortData, useSearch, …
├── services/               ← APPELS HTTP vers le backend
│   ├── api.ts              ← instance axios + GET/POST/PUT/DELETE/PATCH
│   ├── <Entité>Service.ts  ← 1 par entité
│   └── ColumnConfigService.ts
├── models/                 ← types TypeScript
│   ├── <Entité>Model.ts    ← classe entité + métadonnées de recherche + FormDTO
│   ├── BaseModel.ts, EntityModel.ts
│   └── api/                ← RestResponse, pagination, requête
├── components/             ← composants génériques (boutons, formulaires, tableau, popups, navbar, icônes…)
├── stores/                 ← Pinia : thème, langue, disposition, écran de chargement
├── config/                 ← navigations.ts (menu) et i18n.ts
├── lang/french.ts          ← tous les textes en français
├── utils/                  ← download.ts (téléchargement CSV), validators.ts, flagsUtils.ts
└── assets/styles/main.css
```

Fichiers racine à connaître : `.env` (URL de l'API), `vite.config.ts` (alias `@` → `src`, port 5173), `package.json`, `tailwind.config.js`.

### Le chemin d'une action (frontend)

```
View (page)
  → Composable use<Entité>s     (état, messages d'erreur, navigation)
  → Service <Entité>Service.ts  (URL + méthode HTTP)
  → api.ts (axios)  →  Backend
  → RestResponse.handle…()      (convertit la réponse en { data, error, errors, pagination })
```

---

## 4. Mapping fonctionnalité → Backend → Frontend

Legende : `{E}` = l'entité (`DonneesFacebookBrute`, `DonneesFacebookEncoded` ou `ModelesRegressionFacebook`).

### 4.1 Lister avec pagination + tri

| | Où |
|---|---|
| **Route API** | `GET /{entités}?page=0&size=10&sortParam=id,asc` |
| **Backend** | `{E}Controller.getAll…` → `Default{E}Service.getAll…(pageable)` → `{E}Repository.findAll` |
| **Parsing du tri** | `utils/WebUtils.createSortObject` (format `champ,asc;champ2,desc`) |
| **Frontend** | `services/{E}Service.getAll` → `composables/use{E}s.loadXxx` |

> ⚠️ En pratique la liste affichée passe par la **recherche** (4.2), pas par `getAll`. Voir remarque plus bas.

### 4.2 Rechercher / filtrer (c'est ce que la page liste utilise vraiment)

| | Où |
|---|---|
| **Route API** | `POST /{entités}/search?page=&size=&sortParam=` avec un JSON de filtres |
| **Objet de filtre** | `models/dto/{E}Search.java` (champ simple + `xxxMin` / `xxxMax` pour les intervalles) |
| **Construction SQL** | `specification/{E}Specification.java` (LIKE insensible à la casse pour le texte, égalité et intervalles pour nombres/dates) via `WebUtils.addLikeIfPresent` et `addInterval` |
| **Frontend – appel** | `services/{E}Service.search` ← `composables/use{E}s.search{E}s` |
| **Frontend – UI des filtres** | `components/search/GenesisSearch.vue` + `composables/useSearch.ts` |
| **Frontend – quels filtres existent** | `models/{E}Model.ts`, tableau `searchDaoMetadata` (`showInFilter`, `type`, `label`) |
| **Orchestration** | `components/table/EntityTable.vue` + `composables/useEntityTable.ts` (déclenche la recherche au montage, au changement de page, de tri, de filtre) |

**Ajouter un filtre** : il faut le déclarer aux 3 endroits — `{E}Search.java`, `{E}Specification.java`, et `searchDaoMetadata` dans `{E}Model.ts`.

### 4.3 Voir le détail

| | Où |
|---|---|
| **Route API** | `GET /{entités}/{id}` |
| **Backend** | Controller → `Service.get{E}ById` (lève `ResourceNotFoundException` → 404) |
| **Frontend** | Route `/{entités}/:id` → `views/{E}/…DetailsView.vue` → `entities/{E}/…Details.vue` |

### 4.4 Créer

| | Où |
|---|---|
| **Route API** | `POST /{entités}` |
| **Validation** | Annotations dans `models/{E}.java` (`@NotNull`, `@Size`) ; le controller renvoie un 400 avec `errors` par champ |
| **Frontend – page** | Route `/{entités}/create` → `views/{E}/…CreateView.vue` |
| **Frontend – formulaire** | `entities/{E}/…Form.vue` (composants `components/form/GenesisInput.vue`) |
| **Frontend – conversion** | `{E}FormDTO` dans `models/{E}Model.ts` → `composables/use{E}s.create{E}` → `services/{E}Service.create` |
| **Erreurs de validation** | `errors` de la réponse → prop `violations` du formulaire, affichées sous chaque champ |

### 4.5 Modifier

| | Où |
|---|---|
| **Route API** | `PUT /{entités}/{id}` (le service force `setId(id)` puis `save`) |
| **Frontend** | Route `/{entités}/update/:id` → `views/{E}/…UpdateView.vue` → même `…Form.vue` pré-rempli |

### 4.6 Supprimer

| | Où |
|---|---|
| **Route API** | `DELETE /{entités}/{id}` (renvoie succès même si déjà supprimé) |
| **Frontend** | Bouton dans `components/table/EntityRowActions.vue` → événement `request-delete` → `entities/{E}/…List.vue` ouvre `components/popup/DeleteConfirmationPopup.vue` → `composables/use{E}s.delete{E}` → `services/{E}Service.remove` |

### 4.7 Export CSV

| | Où |
|---|---|
| **Route API** | `POST /{entités}/export/csv` (reçoit la liste d'objets en JSON, renvoie un CSV) |
| **Backend** | `Service.export…ToCSV` → `utils/ExportUtils.generateCsv` (réflexion sur les champs de la classe) |
| **Frontend** | `components/button/GenesisExportCsvButton.vue` → `EntityTable` émet `export:csv` → `ListView.onExport` → `services/{E}Service.exportCsv` → `utils/download.ts` |

> L'export envoie **les lignes actuellement affichées** (la page courante), pas toute la table.

### 4.8 Colonnes visibles (configurables)

| | Où |
|---|---|
| **Routes API** | `GET /api/config/columns/{entity}/{list\|detail}` et `PUT` idem |
| **Backend** | `ColumnVisibilityController` → `DefaultColumnVisibilityService` (fichier `config/column-visibility.json`, rechargé automatiquement toutes les 2 s via `@Scheduled`) |
| **Frontend – service** | `services/ColumnConfigService.ts` |
| **Frontend – logique** | `loadColumnConfig` / `saveColumnConfig` dans `composables/use{E}s.ts` |
| **Frontend – UI** | Bouton « Colonnes » dans `EntityTable.vue` → `components/popup/ColumnVisibilityPopup.vue` / `components/table/ColumnVisibilitySelector.vue` |
| **Défaut** | `DEFAULT_LIST_VIEW_FIELDS = ['id']` dans chaque composable (utilisé quand le backend ne renvoie rien) |

### 4.9 Affichage tableau / cartes

| | Où |
|---|---|
| **Frontend seulement** | `components/button/LayoutSwitcher.vue` (bascule) → `layoutMode` dans `use{E}s.ts` (sauvé en `localStorage`, clé `layoutMode_{entité}`) → `entities/{E}/…List.vue` choisit `…Table.vue` (mode `list`) ou `…Grid.vue` (mode `card`, utilise `…Card.vue`) |
| **Ajouter un mode** | Une ligne dans `layoutComponents` de `…List.vue` |

### 4.10 Réponses et erreurs (transversal)

| | Où |
|---|---|
| **Format de réponse** | `dto/RestResponse.java` : `{ status, message, returnCode (1 = OK, 0 = KO), data, errors, timestamp }` |
| **Traduction des erreurs** | `exception/handler/GlobalExceptionHandler.java` (404, 400, 409 contrainte BDD, 500) |
| **Frontend – lecture** | `models/api/RestResponseModel.ts` : `handlePagedResponse` / `handleDataResponse` ; `services/api.ts` retourne aussi le corps des erreurs HTTP (pas d'exception axios pour les 4xx/5xx) |

⚠️ **Cas particulier à connaître :** quand une recherche ne trouve rien, le controller lève `ResourceNotFoundException` → **404** avec `returnCode = 0`. Côté front, ça devient `error = "No … found"` et c'est ce `message` que le tableau affiche à la place des lignes. Ce n'est donc pas une vraie erreur.

### 4.11 Navigation, thème, langue, disposition (frontend uniquement)

| Fonctionnalité | Où |
|---|---|
| Menu latéral / barre du haut | `config/navigations.ts` (liste des liens) + `components/navbar/*` |
| Choix sidebar / topbar | `stores/useLayoutStore.ts` + `layouts/MainLayout.vue` |
| Thème clair / sombre | `stores/useThemeStore.ts` + `components/switcher/ThemeSwitcher.vue` |
| Langue | `stores/useLanguageStore.ts` + `config/i18n.ts` + `lang/french.ts` (seul le français existe) |
| Écran de chargement | `stores/useFreezeScreenStore.ts` + `components/loading/FreezeScreen.vue` (déclenché par le router et par les recherches) |
| Page d'accueil | `views/HomeView.vue` (raccourcis vers liste / création de chaque entité) |
| Page paramètres | `views/settings/SettingsView.vue` |

---

## 5. Table des routes complète

### Backend (préfixe `/face-book-regression`)

| Méthode | URL | Entité |
|---|---|---|
| GET | `/donneesfacebookbrutes` | Brute |
| POST | `/donneesfacebookbrutes/search` | Brute |
| GET | `/donneesfacebookbrutes/{id}` | Brute |
| POST | `/donneesfacebookbrutes` | Brute |
| PUT | `/donneesfacebookbrutes/{id}` | Brute |
| DELETE | `/donneesfacebookbrutes/{id}` | Brute |
| POST | `/donneesfacebookbrutes/export/csv` | Brute |
| … idem avec `/donneesfacebookencodeds` | Encoded |
| … idem avec `/modelesregressionfacebooks` | Modèles |
| GET / PUT | `/api/config/columns/{entity}/{componentType}` | Config colonnes |

### Frontend

| URL | Vue | Nom de route |
|---|---|---|
| `/` | redirige vers `/home` | — |
| `/home` | `HomeView` | `home` |
| `/settings` | `SettingsView` | `settings` |
| `/donneesFacebookBrutes` | `…ListView` | `donneesFacebookBrutelistview` |
| `/donneesFacebookBrutes/:id` | `…DetailsView` | `…detailsview` |
| `/donneesFacebookBrutes/create` | `…CreateView` | `…createview` |
| `/donneesFacebookBrutes/update/:id` | `…UpdateView` | `…updateview` |
| … idem `/donneesFacebookEncodeds…` et `/modelesRegressionFacebooks…` | | |
| tout le reste | `NotFoundView` | `not-found` |

---

## 6. Recettes : « je veux faire X, je touche quoi ? »

### Ajouter une colonne à une table existante

1. **BDD** : ajouter la colonne (Hibernate est en `ddl-auto: none`, il ne la créera pas).
2. **Backend** : `models/{E}.java` (champ + `@Column`), `models/dto/{E}Search.java`, `specification/{E}Specification.java`.
3. **Config colonnes** : `config/column-visibility.json`.
4. **Frontend** : `models/{E}Model.ts` (interface, classe, `searchDaoMetadata`, `FormDTO` : `constructor`, `parse`, `toEntity`), `entities/{E}/…Form.vue`, `…Details.vue`, `…Row.vue`, `…Card.vue`.

### Ajouter un endpoint spécifique (ex. « entraîner un modèle », « prédire »)

1. **Backend** : nouvelle méthode dans `services/interfaces/…Service.java` + `Default…Service.java`, puis un `@PostMapping` dans le controller concerné (ou un nouveau controller). Renvoyer un `RestResponse`.
2. **Frontend** : une fonction dans `services/{E}Service.ts`, l'exposer dans `composables/use{E}s.ts`, puis l'appeler depuis une vue.
3. Si c'est une nouvelle page : `views/…`, une route dans `router/entities/…Routes.ts`, un lien dans `config/navigations.ts`, les textes dans `lang/french.ts`.

### Ajouter une nouvelle page (sans entité)

`views/MaVue.vue` → route dans `router/routes.ts` (dans `children` de `MainLayout`) → lien dans `config/navigations.ts` → textes dans `lang/french.ts`.

### Changer l'URL du backend

`FaceBookRegressionWebapp/.env` → `VITE_APP_API_URL`.

### Changer la connexion base de données

`FaceBookRegression/src/main/resources/application.yml` (section `spring.datasource`).

---

## 7. Attention avant de coder (points relevés dans le code)

### Sécurité / configuration

- **Mots de passe en clair** dans `application.yml` **et** dans `genesis-context.json`. Ne pousse pas ces fichiers sur un dépôt public ; passe plutôt par des variables d'environnement.
- **Incohérence de connexion BDD** : `application.yml` pointe sur le port **5433** avec un mot de passe, alors que `genesis-context.json` indique le port **5432** avec un autre mot de passe. Vérifie lequel correspond à ta base locale.
- **Aucune sécurité** (`securityType: NONE`) et CORS ouvert à toutes les origines (`WebConfig`). OK en local, pas en production.
- `logging.level.root: TRACE` génère énormément de logs. Passe en `INFO`/`DEBUG` si la console devient illisible.
- `ddl-auto: none` : **les tables doivent déjà exister** en base, sinon le backend démarre mais chaque requête échoue.

### Bug probable : la config des colonnes ne s'applique pas au départ

Le frontend appelle `/api/config/columns/donneesFacebookBrute/list`, et le service backend met le nom en **minuscules** (`donneesfacebookbrute`). Mais `config/column-visibility.json` contient les clés `donnees_facebook_brutes`, `donnees_facebook_encoded` et `modeles_regression_facebook` (noms de tables avec underscores). Elles ne correspondent pas, donc le backend renvoie une liste vide et le front retombe sur `['id']` : **la liste n'affiche que la colonne `id` tant que tu n'as pas configuré les colonnes via le popup**. Une fois sauvegardé depuis l'interface, le fichier reçoit les bonnes clés (`donneesfacebookbrute`, …) et ça fonctionne.
Correction possible : renommer les clés du JSON en minuscules sans underscore (`donneesfacebookbrute`, `donneesfacebookencoded`, `modelesregressionfacebook`).

### Autres points

- **`modeleBinaire`** (le modèle ML sérialisé) : côté front, le formulaire envoie le fichier en **base64** et affiche un aperçu comme si c'était une image PNG (`<img src="data:image/png;base64,…">`). Pour un modèle de régression, cet aperçu n'a pas de sens, et le champ apparaît aussi dans les filtres et dans l'export CSV. À adapter selon ton besoin.
- **Message d'erreur d'export CSV** cassé côté front : le template contient `CSV export failed: . Status: .` (les variables sont manquantes).
- **Logs de debug** : les fichiers `…Specification.java` contiennent des `System.out.println("🔍 TEMPLATE DEBUG …")` à chaque recherche.
- **Différences de types Brute / Encoded** : dans `Brute`, `contientEmoji` etc. sont des `Boolean` ; dans `Encoded` ce sont des `Double` (0.0 / 1.0).
- **Interface en français uniquement** ; certains libellés restent en anglais en dur dans les vues (`"Create new …"`, `"Enter …"`).

---

## 8. Code généré non utilisé

Ces fichiers existent mais rien ne les appelle actuellement (tu peux les ignorer ou les supprimer) :

**Backend**
- `utils/ConstraintDisabler.java` (désactivation de contraintes SQL, ~25 Ko)
- `utils/TSRangeConverter.java` (conversion de plages de dates)

**Frontend**
- `components/form/PasswordInput.vue`, `components/common/GenesisDropdown.vue`, `components/form/GenesisSelectSearchCriteria.vue`
- `components/button/GenesisAddButton.vue`, `GenesisBackButton.vue`, `components/loading/GenesisOverlay.vue`, `components/icons/CoreIcon.vue`
- `composables/useTableForm.ts`
- `models/auth/*` (`RegisterDTO`, `UserModel`, `RoleModel`) — il n'y a pas d'authentification
- Deux `LayoutSwitcher.vue` existent : `components/button/` (bascule tableau/cartes, **utilisé**) et `components/switcher/` (bascule sidebar/topbar dans les paramètres, **utilisé**). Ne les confonds pas.

Les composants « select avec recherche » (`GenesisSelectSearch`…) servent aux **clés étrangères** ; comme tes 3 tables n'ont aucune relation (`relationsRules: []`), elles ne sont pas exploitées.

---

## 9. Lancer le projet

```bash
# Backend (nécessite Java 21 et PostgreSQL avec la base « facebook »)
cd FaceBookRegression
./mvnw spring-boot:run          # → http://localhost:9000/face-book-regression  (redirige vers Swagger)

# Frontend (nécessite Node ^20.19 ou >=22.12)
cd FaceBookRegressionWebapp
npm install
npm run serve                   # → http://localhost:5173   (npm run dev lance aussi prettier avant)
```

Le dossier `node_modules/` (dans le zip du front) et `target/` (dans le zip du back) sont générés : tu peux les ignorer, ils se recréent avec `npm install` et `mvn`.
