La version pilote doit permettre à deux personnes de gérer la même page Facebook dans des espaces indépendants. Un utilisateur peut aussi lancer une collecte sur A et consulter les prédictions de B dans un autre onglet. Le rattachement entre un compte Vinany et une page Facebook délimite toutes les opérations. Il est créé automatiquement dès la première collecte avec un identifiant de page et un jeton.

[Décisions fonctionnelles](Comptes%20et%20pages%20dans%20Vinany.md) | [Tutoriel actuel](https://docs.google.com/document/d/1eoEj6O8WRvc27uwUNv0by7wk5qcgjOKPams_406FI70) | La conception s’appuie sur la révision `dee891a` et les modifications locales au 27 décembre 2026. Les contrats, noms de tables et seuils techniques ci-dessous sont proposés pour le pilote. Aucun changement applicatif n’est livré dans ce document. Ce fichier fait référence et remplace l’export PDF antérieur.

# 1. Architecture et UML

## Frontières des composants

Conserver Vue 3, Spring Boot 3.3.6, Java 21, PostgreSQL et Weka 3.8.6. Un seul serveur Spring suffit au pilote. L’ensemble fonctionne en local, sans déploiement prévu pour l’instant. Séparer dans ce serveur la sécurité, les accès Meta, les traitements et le stockage. Un exécuteur à capacité limitée traite les tâches longues. PostgreSQL conserve leur état.

```mermaid
flowchart LR
    N["Navigateur<br/>Vue 3"] -->|"/vinany et cookie de session"| V["Proxy Vite<br/>localhost:5173"]
    V --> S
    subgraph API["Spring Boot, 127.0.0.1:9000"]
        S["Sécurité et session"] --> P["Comptes et pages"]
        S --> E["Exécuteur de tâches"]
        S --> R["Prédiction et conseils"]
        P --> F["Accès Meta"]
        E --> F
        E --> W["Weka"]
        R --> W
    end
    F --> M["Graph API v27.0"]
    P --> DB[("PostgreSQL")]
    E --> DB
    R --> DB
    E --> FS["Fichiers par exécution"]
```

## Conventions de code

Les ajouts du pilote suivent les [conventions du dépôt](../../AGENTS.md#conventions-de-code), qui font référence. Elles couvrent la documentation Swagger, les annotations, la répartition des classes, la validation, les erreurs et l’organisation de Vue.

Chaque nouvelle route de cette conception apparaît dans Swagger avec ses codes de réponse, notamment 401, 403, 404, 409 et 422 lorsqu’ils s’appliquent. Déclarer l’en-tête `X-Vinany-Rattachement` et l’authentification par cookie de session. Marquer `accessToken` et les mots de passe en écriture seule avec `@Schema(accessMode = Schema.AccessMode.WRITE_ONLY)`.

## Parcours d’accès

Seule la page d’accueil est publique. Elle présente Vinany et mène à l’inscription ou à la connexion. Aucune prédiction ni donnée n’est servie sans session.

Un rattachement est soit `NON_ENREGISTREE`, soit `ENREGISTREE`. Ces deux valeurs viennent de la table `type_rattachement`. Les deux types utilisent les mêmes tables, contrôles et services. Seule la gestion du jeton change.

| Situation | Fonctions disponibles | Jeton |
| - | - | - |
| Visiteur sans session | Accueil, information sur les données, inscription, connexion | Aucun |
| Compte sans page | Démarrage rapide, « Mes pages », réglages du compte | Saisi au lancement |
| Page non enregistrée | Toutes les fonctions métier sur cette page | Demandé à chaque collecte, gardé en mémoire le temps de la tâche |
| Page enregistrée | Toutes les fonctions métier, fiche, diagnostic et renouvellement | Chiffré en base et réutilisé |

```mermaid
flowchart TD
    A["Accueil public"] --> B{"Session active ?"}
    B -->|Non| C["Inscription ou connexion"]
    B -->|Oui| D["Espace connecté"]
    C --> D
    D --> E["Démarrage rapide<br/>identifiant, jeton, période"]
    D --> F["Mes pages"]
    E --> G["Page non enregistrée"]
    F -->|"Identifiant et jeton"| H["Page enregistrée"]
    F -->|"Connexion Facebook"| H
    G -->|"Enregistrer"| H
    H -->|"Oublier le jeton"| G
    G --> I["Entraînement, prédiction et conseils"]
    H --> I
```

## Identité des requêtes

Le compte vient de la session. Vue transmet l’identifiant interne du rattachement sélectionné, jamais un compte à utiliser. Spring charge ce rattachement avec son propriétaire avant tout accès, y compris une lecture par ID, une progression, un fichier ou une prédiction. Un identifiant Facebook public ne suffit pas à obtenir des données.

Les routes ci-dessous sont relatives à `/vinany`. Conserver les chemins actuels avec l’en-tête `X-Vinany-Rattachement` pour les opérations métier. Les routes de session, le démarrage rapide, la liste des pages et les préférences fonctionnent sans page active. Pour `/pages/{id}`, l’identifiant du chemin fait foi et toute incohérence avec l’en-tête est refusée.

| Action | Contrat proposé | Réponse attendue |
| - | - | - |
| Inscription et session | `POST /auth/inscription`, `POST /auth/connexion`, `GET /auth/moi`, `POST /auth/deconnexion` | Compte public ou fin de session. Aucun secret renvoyé. |
| Compte | `POST /auth/mot-de-passe`, `DELETE /auth/moi` | Changement avec l’ancien mot de passe. Suppression du compte après nouvelle saisie du mot de passe. |
| Démarrage rapide | `POST /collecte/rapide` avec `pageId`, `accessToken`, `since`, `until` et `enregistrer` | HTTP 202, identifiants du rattachement et de l’exécution. Le jeton n’est jamais renvoyé. |
| Gestion des pages | `GET /pages`, `POST /pages`, `GET /pages/{id}`, `PATCH /pages/{id}`, `DELETE /pages/{id}` | Liste du compte avec date de dernière utilisation, enregistrement avec identifiant et jeton, fiche, alias local, suppression définitive. Le nom officiel vient de Meta. |
| Page active | `PUT /pages/{id}/active` | Mise à jour de la date de dernière utilisation, à chaque choix dans le sélecteur. |
| Jeton d’une page | `PUT /pages/{id}/acces`, `DELETE /pages/{id}/acces` | Enregistrement ou renouvellement après vérification. L’oubli du jeton rend la page non enregistrée. |
| Autorisation Facebook | `POST /facebook/autorisation`, `GET /facebook/retour`, `GET /facebook/choix/{ref}`, `POST /facebook/choix/{ref}/confirmer` | URL de consentement, retour contrôlé, liste temporaire, bilan par page. |
| Diagnostic | `POST /pages/{id}/verifier`, `POST /pages/{id}/reconnecter` | Diagnostic actualisé ou nouvelle autorisation liée à cette page. |
| Traitements | `POST /collecte/lancer-async`, `POST /entrainement/lancer-async`, `GET /executions/{id}` | HTTP 202 et identifiant, puis état, compteurs, avertissements et résultat. |
| Modèles | `GET /modelesclassificationfacebooks`, `POST /simulation/predire` | Versions autorisées sans binaire, puis prédiction et versions réellement utilisées. |
| Colonnes visibles | `GET`, `PUT` et `DELETE /api/config/columns/{entity}/{componentType}` | Réglage du compte ou valeurs par défaut. `DELETE` rétablit les valeurs par défaut. |

Conserver les objets métier directs, `RestResponse` pour les entités et les alias de prédiction et de recommandation. Les nouveaux appels renvoient un code exploitable et un message français. Distinguer absence de session (401), protection CSRF ou droit insuffisant (403), ressource hors périmètre ou inconnue (404), conflit (409) et demande inexploitable (422). Ne pas renvoyer les détails internes de Meta ou de PostgreSQL.

Une collecte lancée par `POST /collecte/lancer-async` sur une page non enregistrée reçoit le statut 422 avec le code `JETON_REQUIS`. Vue propose alors le formulaire rapide, prérempli avec l’identifiant de la page.

## Démarrage rapide

```mermaid
sequenceDiagram
    actor U as Utilisateur
    participant V as Vue
    participant S as Spring
    participant M as Meta
    participant DB as PostgreSQL
    U->>V: Identifiant, jeton et période
    V->>S: POST /collecte/rapide
    S->>M: Lire l’identité du jeton
    M-->>S: Identifiant et nom de la page
    alt Jeton refusé ou autre page
        S-->>V: 422 et motif lisible
    else Page confirmée
        S->>DB: Créer ou retrouver le rattachement
        S->>DB: Créer l’exécution sans le jeton
        S-->>V: 202, rattachement et exécution
        S->>M: Collecter avec le jeton en mémoire
        S->>DB: Enregistrer les publications
        S->>S: Effacer le jeton de la mémoire
        V->>S: Suivre GET /executions/{id}
    end
```

1. Vérifier auprès de Meta que le jeton appartient à la page indiquée, comme le fait déjà `verifierTokenDePage`. Ne rien créer en cas d’échec.

2. Rechercher le rattachement du compte pour cet identifiant Facebook. S’il n’existe pas, l’insérer avec le type `NON_ENREGISTREE` et le nom officiel. S’il existe, le réutiliser avec son historique. L’unicité `(utilisateur_id, fb_page_id)` évite un doublon en cas de double clic.

3. Transmettre le jeton à la tâche en mémoire uniquement. Ne l’écrire ni dans `execution`, ni dans la clé d’idempotence, ni dans les journaux. L’effacer à la fin de la tâche, quel que soit le résultat.

4. Si `enregistrer` est coché, chiffrer le jeton et passer le rattachement en `ENREGISTREE`. Sans cette option, une page déjà enregistrée garde son jeton actuel.

5. Sélectionner cette page dans l’onglet et afficher la progression.

Un arrêt du serveur fait perdre le jeton en mémoire. L’exécution passe alors en `ERREUR` et l’utilisateur relance la collecte en ressaisissant son jeton. L’entraînement et la prédiction n’appellent pas Meta et ne demandent jamais de jeton.

## Compatibilité des routes

Après authentification, les anciens appels métier sans en-tête peuvent cibler l’unique rattachement du compte. Avec zéro ou plusieurs rattachements, demander un choix explicite. Ne jamais revenir à la configuration globale. Conserver les routes synchrones autorisées avec le même service et leurs formats de réponse. Les anciennes consultations de progression sont bornées au rattachement.

`GET /configuration/facebook` peut fournir une projection masquée de la page active. Retirer l’écriture de jetons par `PUT` sur cette route et renvoyer un message orientant vers le démarrage rapide ou « Mes pages ». Documenter aussi l’authentification obligatoire et la fermeture des écritures de binaires. Ces changements exigent une mise à jour coordonnée du frontend et de l’API.

# 2. PostgreSQL et migration

## Classes et cardinalités

Un compte possède plusieurs rattachements. Un rattachement non enregistré n’a pas de ligne dans `acces_facebook`. Un rattachement enregistré peut avoir un jeton inexploitable après une révocation. Une exécution d’entraînement produit au plus une version par cible. Le schéma ci-dessous décrit les données actives.

```mermaid
erDiagram
    utilisateur ||--o{ rattachement_page : possede
    utilisateur ||--o{ preference_colonnes : regle
    rattachement_page ||--o| acces_facebook : "jeton si enregistree"
    rattachement_page ||--o{ execution : lance
    rattachement_page ||--o{ donnees_facebook_brutes : contient
    donnees_facebook_brutes ||--o| donnees_facebook_encoded : "encodee en"
    execution |o--o{ donnees_facebook_brutes : "derniere collecte"
    execution ||--o{ modeles_classification_facebook : "au plus un par cible"
    execution ||--o{ artefact_execution : produit
    utilisateur {
        uuid id PK
        text identifiant UK
        text empreinte_mot_de_passe
        int version_securite
    }
    rattachement_page {
        uuid id PK
        uuid utilisateur_id FK
        text fb_page_id
        text nom_officiel
        varchar type_code FK
    }
    acces_facebook {
        uuid rattachement_id PK
        bytea jeton_chiffre
        bytea nonce
        text version_cle
    }
    execution {
        uuid id PK
        uuid rattachement_id FK
        varchar type_code FK
        varchar etat_code FK
    }
    donnees_facebook_brutes {
        int id PK
        uuid rattachement_id FK
        text fb_post_id
    }
    donnees_facebook_encoded {
        int id PK
        uuid rattachement_id FK
        text fb_post_id
    }
    modeles_classification_facebook {
        int id PK
        uuid rattachement_id FK
        uuid execution_id FK
        varchar variable_cible FK
    }
    preference_colonnes {
        uuid utilisateur_id PK
        varchar entite_code PK, FK
        varchar vue_code PK, FK
        jsonb colonnes
    }
    artefact_execution {
        uuid id PK
        uuid execution_id FK
        text chemin_relatif
    }
```

## Tables et contraintes

| Table | Contenu et contraintes proposés |
| - | - |
| `utilisateur` | UUID, identifiant normalisé unique, empreinte du mot de passe, `statut_code`, version de sécurité, indicateur de mot de passe à changer, dates de création et de dernière connexion. Normaliser de la même façon à l’inscription et à la connexion. |
| `rattachement_page` | UUID, `utilisateur_id`, `fb_page_id` texte, nom officiel, alias, `type_code`, date de dernière utilisation, version de modification. Unicité sur le couple utilisateur et page Facebook. |
| `acces_facebook` | Uniquement pour une page enregistrée. Clé primaire et étrangère `rattachement_id`, jeton chiffré, nonce, version de clé, application Meta, dates d’émission, d’expiration, de fin d’accès aux données et de contrôle, `etat_code`, code d’erreur filtré. |
| `acces_permission` | Permissions accordées à un accès. Clé primaire `(rattachement_id, permission_code)`, avec une clé étrangère vers `acces_facebook` et une vers `permission_meta`. |
| `execution` | UUID, rattachement, `type_code`, `etat_code`, `etape_code`, période ou paramètres, dates, battement de vie, progression, résultat par cible, clé d’idempotence, version d’encodeur et empreinte du jeu de données. |
| `donnees_facebook_brutes` | Conserver les colonnes et ID existants. Ajouter le rattachement et la dernière collecte. Unicité sur `(rattachement_id, fb_post_id)`. |
| `donnees_facebook_encoded` | Même clé métier, plus une référence à la ligne brute correspondante. Interdire les paires entre rattachements différents par clé étrangère composite. |
| `modeles_classification_facebook` | Conserver l’ID et le binaire. Ajouter rattachement, entraînement, `algorithme_code`, `verdict_code`, `compatibilite_code`, volume, seuils, rapport, empreinte du schéma et format. La colonne existante `variable_cible` devient une clé étrangère vers `cible`. Unicité sur entraînement et cible. |
| `preference_colonnes` | Clé primaire `(utilisateur_id, entite_code, vue_code)`, liste ordonnée des colonnes, date de modification. Une ligne absente signifie valeurs par défaut. |
| `artefact_execution` | Exécution, `type_code`, chemin relatif interne, taille et empreinte. Les téléchargements vérifient le propriétaire via l’exécution. Aucun chemin arbitraire reçu du client. |

Utiliser des clés étrangères composites pour garantir que le modèle et son entraînement, ou une publication et sa collecte, partagent le même rattachement. Interdire l’effacement en cascade par la base. Les suppressions demandées passent par un service dédié. Conserver la date de publication UTC existante et utiliser `timestamptz` pour les nouveaux événements. L’heure des caractéristiques reste locale.

Indexer les publications par rattachement, date de publication et ID. Indexer les modèles par rattachement, cible, date d’entraînement décroissante et ID décroissant. Un [index unique partiel PostgreSQL](https://www.postgresql.org/docs/current/indexes-partial.html) borne à une tâche de collecte ou d’entraînement active par rattachement. Les comptes indépendants ne se bloquent pas entre eux. La clé composite `(rattachement_id, fb_post_id)` de la table encodée référence celle de la table brute. Pour les modèles, contrôler l’unicité sur `(execution_id, variable_cible)` et le lien `(rattachement_id, execution_id)` vers `execution(rattachement_id, id)` avec contrainte unique sur la paire référencée.

## Tables de référence

Toute liste de valeurs fixes utilisée par le schéma est placée dans une table de référence, liée par clé étrangère. Ne pas utiliser de `CHECK` listant des valeurs ni de type `ENUM` PostgreSQL.

| Table de référence | Colonne liée | Valeurs initiales |
| - | - | - |
| `statut_utilisateur` | `utilisateur.statut_code` | `ACTIF`, `DESACTIVE` |
| `type_rattachement` | `rattachement_page.type_code` | `NON_ENREGISTREE`, `ENREGISTREE` |
| `etat_acces` | `acces_facebook.etat_code` | `VALIDE`, `PARTIEL`, `EXPIRE`, `REVOQUE`, `DROIT_MANQUANT` |
| `permission_meta` | `acces_permission.permission_code` | Les quatre permissions décrites dans la partie 4 |
| `type_execution` | `execution.type_code` | `COLLECTE`, `ENTRAINEMENT`, `REPRISE` |
| `etat_execution` | `execution.etat_code` | `EN_ATTENTE`, `EN_COURS`, `TERMINE`, `PARTIEL`, `ERREUR` |
| `etape_execution` | `execution.etape_code`, facultative | `RECUPERATION_POSTS`, `TRAITEMENT_POSTS`, `ENCODAGE`, `SAUVEGARDE`, `GENERATION_CSV`, `ENTRAINEMENT_MODELES` |
| `cible` | `modeles_classification_facebook.variable_cible` | `reactions_classe`, `commentaires_classe`, `vues_classe` |
| `algorithme` | `modeles_classification_facebook.algorithme_code` | `J48_CONTRAINT`, `RANDOM_FOREST` |
| `verdict` | `modeles_classification_facebook.verdict_code` | `FIABLE`, `NON_FIABLE`, `INSUFFISANT` |
| `compatibilite_modele` | `modeles_classification_facebook.compatibilite_code` | `COMPATIBLE`, `INCOMPATIBLE`, `NON_VERIFIE` |
| `type_artefact` | `artefact_execution.type_code` | `TRACE_BRUTE`, `TRACE_ENCODEE`, `JEU_ENTRAINEMENT`, `RAPPORT` |
| `entite_affichable` | `preference_colonnes.entite_code` | `donneesfacebookbrute`, `donneesfacebookencoded`, `modelesclassificationfacebook` |
| `type_vue` | `preference_colonnes.vue_code` | `list`, `detail` |

Toutes suivent la même structure. Exemple avec le type de rattachement :

```sql
CREATE TABLE type_rattachement (
    code    VARCHAR(100) PRIMARY KEY,
    libelle VARCHAR(100) NOT NULL,
    ordre   SMALLINT     NOT NULL DEFAULT 0
);

INSERT INTO type_rattachement (code, libelle, ordre) VALUES
    ('NON_ENREGISTREE', 'Non enregistrée', 1),
    ('ENREGISTREE',     'Enregistrée',     2);

-- Dans rattachement_page
type_code VARCHAR(100) NOT NULL REFERENCES type_rattachement (code)
```

Le code sert de clé primaire. Il reste lisible dans les tables liées, évite une jointure pour filtrer et permet à l’index partiel sur `etat_code` de borner les tâches actives. Un identifiant numérique obligerait cet index à dépendre de numéros sans signification.

Les scripts SQL insèrent ces valeurs. L’application les lit sans pouvoir les modifier. L’API renvoie le code et le libellé, et Vue affiche le badge à partir du code. Ajouter une valeur demande une ligne SQL, puis une adaptation du code si elle change un comportement. Interdire la suppression d’une valeur utilisée grâce à la clé étrangère.

La cohérence entre `type_code` et la présence d’une ligne dans `acces_facebook` relève du service, dans une seule transaction. Elle n’est pas portée par une contrainte SQL.

```mermaid
erDiagram
    statut_utilisateur ||--o{ utilisateur : qualifie
    type_rattachement ||--o{ rattachement_page : qualifie
    etat_acces ||--o{ acces_facebook : qualifie
    acces_facebook ||--o{ acces_permission : accorde
    permission_meta ||--o{ acces_permission : designe
    type_execution ||--o{ execution : qualifie
    etat_execution ||--o{ execution : qualifie
    etape_execution |o--o{ execution : situe
    type_artefact ||--o{ artefact_execution : qualifie
    cible ||--o{ modeles_classification_facebook : vise
    algorithme ||--o{ modeles_classification_facebook : produit
    verdict ||--o{ modeles_classification_facebook : evalue
    compatibilite_modele ||--o{ modeles_classification_facebook : qualifie
    entite_affichable ||--o{ preference_colonnes : concerne
    type_vue ||--o{ preference_colonnes : concerne
```

## Suppression des données

Un service unique applique l’ordre des suppressions dans une transaction. Il refuse l’opération avec le statut 409 si une tâche est active sur la page.

| Action | Effet | Confirmation |
| - | - | - |
| Oublier le jeton | Supprimer les permissions et la ligne `acces_facebook`, puis passer la page en `NON_ENREGISTREE`. Conserver publications, modèles et rapports. | Bouton de confirmation |
| Supprimer une page | Supprimer permissions, accès, artefacts, modèles, lignes encodées, lignes brutes, exécutions, puis rattachement. | Saisie du nom de la page |
| Supprimer le compte | Appliquer la suppression à chaque page, puis effacer les préférences et l’utilisateur. Fermer toutes les sessions. | Saisie du mot de passe |

Effacer les fichiers après validation de la transaction. Consigner les échecs par identifiant technique et les reprendre au démarrage. Un autre compte lié à la même page Facebook conserve ses données.

Meta demande à chaque application d’indiquer [comment obtenir l’effacement des données](https://developers.facebook.com/docs/development/create-an-app/app-dashboard/data-deletion-callback). Une page Vue publique, `/donnees-personnelles`, décrit ces actions, le contact du responsable et le sort des sauvegardes. Elle rappelle aussi que l’autorisation accordée à l’application se retire dans les réglages Facebook. Le rappel automatique de Meta exige HTTPS et reste hors du pilote local.

## Préférences de colonnes

`DefaultColumnVisibilityService` lit et réécrit un fichier commun. Un réglage modifie donc l’affichage de tous. Conserver `config/column-visibility.json` comme source des valeurs par défaut, en lecture seule, et enregistrer les choix dans `preference_colonnes`.

Conserver les routes et l’enveloppe `RestResponse` actuelles. L’utilisateur vient de la session, jamais de l’URL. Refuser une entité, un type de vue ou une colonne inconnus. Retirer `modeleBinaire` des valeurs par défaut et des choix possibles. Le réglage vaut pour toutes les pages du compte.

## Reprise de l’existant

État relevé le 27 décembre 2026 dans la base locale, en lecture seule.

| Élément | Constat | Traitement |
| - | - | - |
| Publications | 1 545 lignes brutes et 1 545 lignes encodées, même ensemble de `fb_post_id`, toutes datées et préfixées par l’identifiant de VDFI | Rattacher à VDFI après confirmation auprès de Meta |
| Modèles | 3 modèles entraînés sur 1 545 lignes, un par cible | Rattacher à une exécution de reprise |
| Traces de VDFI | Collectes du 27 décembre de 904 et 1 545 publications | Conserver comme preuves de volume |
| Anciennes traces | 13 fichiers `trace_collecte` de 102 à 124 publications, au plus 2 correspondances approchées avec la base | Mettre de côté avec leurs fichiers `trace_encoded`, sans import |

Les traces ne contiennent ni `fb_post_id` ni identifiant de page. Elles ne suffisent pas à prouver une provenance. Ajouter ces deux colonnes aux traces produites par le pilote.

1. Vérifier qu’aucun traitement n’est actif et relever de nouveau cet état. Constituer une sauvegarde protégée de la base et des CSV et éprouver sa restauration hors de la base de travail. Relever les décomptes, doublons, dates, cibles, verdicts, empreintes et prédictions de référence.

2. Préparer dans `Vinany/sql/` des migrations numérotées, avec préconditions et journal de reprise. Ajouter les nouvelles tables et les liens d’abord facultatifs. Pour une installation neuve, exécuter `create.sql`, puis 01, 02 et 04. Ne pas rejouer la création sur une base existante.

3. Faire désigner le compte destinataire par l’opérateur et confirmer la page via Facebook. Ne jamais donner l’historique au premier inscrit. Recouper chaque publication avec les preuves disponibles. Le préfixe d’un ID, l’ordre des lignes et la page courante ne suffisent pas à eux seuls. Relire auprès de Meta un échantillon des publications avec le jeton de la page confirme leur appartenance.

4. Rattacher les paires vérifiées par `fb_post_id`. Justifier séparément la provenance des modèles par les rapports, les dates et le volume du jeu d’apprentissage. Créer des exécutions de reprise identifiables, sans inventer les liens entre modèles. Conserver les versions `NON_FIABLE` et les fichiers d’origine. Laisser sans rattachement les lignes ambiguës, orphelines ou sans ID, avec leur motif dans `journal_reprise`. La bascule reste bloquée tant qu’elles ne sont pas traitées.

5. Remplacer la configuration unique par une page enregistrée du compte destinataire. Si le jeton existant est encore valide pour cette page, le transférer chiffré. Sinon, demander un nouveau jeton. Retirer le secret en clair de la base active et désactiver les valeurs globales après contrôle. Ne jamais recopier le secret dans le journal de migration.

6. Pendant la bascule, suspendre les écritures. Créer les contraintes composites, puis retirer les unicités globales `ux_brutes_fb_post_id` et `ux_encoded_fb_post_id` avant la deuxième inscription de la même page. Imposer les clés obligatoires sur les tables actives, vérifier les volumes et les correspondances, puis ouvrir les accès.

**Condition de reprise.** Pour chaque table, le nombre initial égale les éléments repris plus les éléments isolés, avec un motif par exception. Comparer les empreintes des modèles et les résultats du même brouillon avant et après. Un écart inexpliqué bloque la bascule. En cas d’échec, maintenir les écritures fermées, restaurer la copie vérifiée et l’ancienne version isolée, puis réconcilier toute écriture intervenue depuis la sauvegarde.

## Séquence des migrations

| Script dans `Vinany/sql/` | Effet attendu |
| - | - |
| `01_comptes_et_pages.sql` | Créer et remplir leurs tables de référence, puis créer les comptes, les rattachements, les accès et les préférences de colonnes. Permettre la validation du destinataire avec les fonctions historiques bloquées. |
| `02_executions_et_liens.sql` | Créer et remplir les autres tables de référence, puis créer exécutions, fichiers et journal de reprise, puis ajouter les colonnes facultatives. Maintenir les contraintes historiques pendant la préparation. |
| `03_reprise_controlee.sql` | Rattacher les paires et les modèles au compte désigné, consigner les exceptions et vérifier les totaux. Confier le chiffrement à une commande Spring hors ligne, sans secret dans le SQL. |
| `04_contraintes_et_bascule.sql` | Vérifier les préconditions, imposer les liens et remplacer les anciennes unicités par des unicités par page. Applicable aussi après 02 sur une base neuve. |
| `05_fin_acces_donnees.sql` | Ajouter la fin d’accès aux données au diagnostic du jeton. Une colonne facultative, sans effet sur les lignes existantes. |

## Bilan de la phase 0

Réalisée le 27 décembre 2026. La sauvegarde (base et 31 CSV) a été restaurée dans des bases séparées, avec les mêmes empreintes que l’original.

**Collecte de contrôle en v27.0.** Du 1er septembre au 27 décembre 2026, sur une copie de la base. Les 105 publications de la période sont retrouvées sans doublon, avec les mêmes types et sans mesure absente. Les vues, réactions et commentaires n’ont fait qu’augmenter. Les refus `(#10)` sur certaines vidéos existaient déjà en v21.0.

**Écart corrigé en phase 3.** Une collecte partielle recalcule `nb_posts_7j`, `nb_posts_30j` et `jours_depuis_dernier_post` à partir des seules publications de la période demandée. Sur ce contrôle, `nb_posts_30j` est devenu faux pour 42 publications sur 105. Calculer ces compteurs avec les publications déjà en base.

**Migration de la base `vinany`.** Les scripts 01 à 03 sont appliqués. Les 1 545 paires et les 3 modèles sont rattachés à VDFI, sans ligne isolée. Les données d’origine et les prédictions de référence sont identiques avant et après. L’application actuelle fonctionne sur ce schéma.

| Point en attente | Traitement |
| - | - |
| Compte `nomena` | Créé désactivé et sans mot de passe. L’activer avec la commande de réinitialisation livrée en phase 1. |
| Jeton de VDFI | En clair dans `configuration_facebook` jusqu’à la commande `--reprendre-jeton` livrée en phase 2, qui le chiffre, passe la page en `ENREGISTREE` et efface l’ancienne valeur. |
| Lignes ajoutées par l’application actuelle | Elles arrivent sans rattachement. Rejouer 03 avant la bascule. |
| `04_contraintes_et_bascule.sql` | Éprouvé sur une copie. À exécuter avec la version qui gère les comptes et les pages. |

# 3. Sécurité des comptes

## Session Spring Security

Ajouter `spring-boot-starter-security` et les tests associés dans `Vinany/pom.xml`. Une session serveur convient à cette application web. Définir une chaîne de filtres avec refus par défaut, exceptions explicites pour l’inscription, la connexion, le démarrage CSRF et le retour OAuth contrôlé. La page d’accueil et l’information sur les données sont servies par Vue et n’appellent aucune route métier. Protéger aussi Swagger, les exports et les anciens contrôleurs. Les contrôles de propriété restent dans les services et les requêtes.

| Sujet | Règle proposée |
| - | - |
| Mot de passe | [PasswordEncoder Spring](https://docs.spring.io/spring-security/reference/servlet/authentication/passwords/password-encoder.html) avec Argon2id et sel individuel. Partir des [paramètres OWASP](https://cheatsheetseries.owasp.org/cheatsheets/Password_Storage_Cheat_Sheet.html), ajuster après mesure sur la machine du pilote. Ne jamais journaliser ni restituer le mot de passe. |
| Changement et oubli | Exiger l’ancien mot de passe pour le changer. En cas d’oubli, le responsable du pilote lance une commande Spring locale qui affiche une seule fois un mot de passe provisoire. Imposer son remplacement à la connexion suivante. |
| Fermeture des sessions | Incrémenter `version_securite` à chaque changement ou réinitialisation. Comparer cette valeur à celle de la session à chaque requête, afin de fermer les sessions ouvertes même si la commande tourne dans un autre processus. |
| Session | Renouveler l’identifiant après connexion, invalider la [session Spring](https://docs.spring.io/spring-security/reference/servlet/authentication/session-management.html) à la déconnexion et après inactivité. Cookie HttpOnly et SameSite=Lax. Attribut Secure désactivé en HTTP local et obligatoire lors d’un futur passage en HTTPS. Refuser la réutilisation d’une session expirée. |
| Requêtes Vue | `GET /auth/csrf` fournit le jeton à garder en mémoire. L’envoyer sur les écritures dès l’inscription et la connexion. Le renouveler après connexion et déconnexion selon les [règles CSRF de Spring](https://docs.spring.io/spring-security/reference/servlet/exploits/csrf.html). |
| Origines | Remplacer `allowedOriginPatterns("*")` de `WebConfig`. Utiliser une seule origine, `http://localhost:5173`, avec un proxy Vite de `/vinany` vers `http://127.0.0.1:9000`. Définir `VITE_APP_API_URL=/vinany`. Un appel direct de `localhost` vers `127.0.0.1` changerait de site et le cookie `SameSite=Lax` ne serait pas envoyé. Si deux origines deviennent nécessaires, fournir une [liste CORS exacte](https://docs.spring.io/spring-security/reference/servlet/integrations/cors.html) et transmettre les cookies seulement vers l’API. |
| Usage abusif | Limiter les tentatives par compte et adresse, temporiser les échecs, employer des erreurs neutres. Journaliser les événements par ID technique sans contenu sensible. |

## Bilan de la phase 1

Réalisée le 27 décembre 2026 : inscription, connexion, session, mot de passe, commande de réinitialisation, suppression d’un compte sans page, accueil public, information sur les données et colonnes par compte.

| Choix | Effet |
| - | - |
| Accès aux données | Réservé aux comptes qui possèdent au moins une page. En pratique, seul le compte de reprise ouvre les écrans métier. Sur une base neuve, ils restent fermés jusqu’à la phase 2. |
| Limite à lever en phase 2 | Ce contrôle ouvre toutes les données, sans distinguer les pages. Le remplacer par un contrôle par page avant de permettre à d’autres comptes d’en rattacher une. |
| Tentatives | Cinq échecs par compte et adresse, trente par adresse, puis cinq minutes d’attente. Compteurs en mémoire, remis à zéro au redémarrage. |
| Suppression du compte | Refusée avec le statut 409 si une page est rattachée. La suppression complète arrive en phase 3. |
| Swagger | Accessible avec une session. Ses essais d’écriture sont refusés, faute de jeton CSRF. |

Vérifié sur des bases de test : 61 tests Java, 15 tests Vue, puis dans le navigateur l’inscription, le changement imposé, la fin de session, la déconnexion sur deux onglets, les colonnes, l’export, l’entraînement, la prédiction et les conseils. Aucun appel à Meta n’a été fait pendant cette phase.

## Secrets et modèles

Chiffrer uniquement les jetons des pages enregistrées. Proposer le [chiffrement authentifié AES-GCM](https://cheatsheetseries.owasp.org/cheatsheets/Cryptographic_Storage_Cheat_Sheet.html) via la bibliothèque Java standard, avec clé de 256 bits hors de la base, nonce unique par chiffrement et rattachement comme donnée associée. Séparer clé de chiffrement, secret Meta et mot de passe SQL. Associer une version de clé à chaque ligne. Pour une rotation, lire l’ancienne version, réécrire avec la nouvelle, vérifier les décomptes avant retrait. Une clé manquante ou une donnée altérée bloque l’accès sans retour au texte clair.

Les URL Graph construites par `FacebookGraphApiService` contiennent le jeton, y compris les liens `paging.next`. Filtrer ces URL dans les journaux et les messages d’erreur, notamment dans `erreurApi`. Le jeton saisi reste dans un champ masqué, vidé après l’envoi, sans stockage dans le navigateur.

Le backend est seul autorisé à produire les binaires Weka. Exclure `modeleBinaire` des réponses et exports. La liste actuelle les renvoie et pèse 12,7 Mo pour trois modèles. Fermer les créations et mises à jour de binaires par les routes génériques. Vérifier provenance et intégrité avant toute lecture Java, borner les classes et tailles acceptées et isoler les anciens formats non vérifiés. Une empreinte seule ne prouve pas la provenance. Interdire tout chargement arbitraire par le programme autonome.

## Sécurité du pilote

Dès la première phase, restreindre l’accès aux routes métier encore globales. Les risques actuels concernent les accès sans authentification, les origines trop larges, le jeton en clair et l’import de binaires. Vérifier les journaux HTTP, les traces Graph, les sauvegardes et les exports existants avant l’ouverture. Les pages non enregistrées sont conservées jusqu’à leur suppression par l’utilisateur, sans purge automatique. Définir avec le responsable du pilote la durée de conservation des sauvegardes.

Garder l’API sur `127.0.0.1`. L’hébergement, le nom de domaine et le HTTPS feront l’objet d’une étude distincte avant toute ouverture.

# 4. Jetons et Facebook Login

## Bilan de la phase 2

Réalisée le 28 décembre 2026 : rattachements, jetons chiffrés, « Mes pages », fiche, sélecteur et contrôle de la page à chaque requête.

| Choix | Effet |
| - | - |
| Accès aux données | Les requêtes métier lisent encore toutes les lignes. Elles sont ouvertes à la seule page reprise, tant qu’aucune autre page ne possède de lignes. Lever cette restriction en phase 3, après le filtrage par rattachement. |
| État du jeton | Un contrôle réussi donne `PARTIEL` : l’identité est confirmée, pas les droits ni l’échéance. `VALIDE` attend le diagnostic de la phase 5. |
| Compte par défaut | `admin` / `vinany`, créé au démarrage s’il manque et si l’API écoute en local. Exception voulue à la règle des 12 caractères, pour simplifier le pilote. |
| Panne de Meta | L’état précédent et l’ancien jeton sont conservés. |
| Suppression | Page sans historique uniquement, après saisie de son nom. Un compte se supprime si aucune de ses pages n’a d’historique. |
| Lignes collectées | Rattachées à la page dès l’enregistrement. Les modèles entraînés le seront en phase 4. |

Vérifié par 102 tests Java et 22 tests Vue, puis dans le navigateur avec un serveur Meta simulé. Essai réel en lecture seule avec les pages e-Fanamby et VDFI, sur des bases de test : ajout, refus du jeton de l’autre page et d’un jeton abîmé, contrôle, deux collectes identiques sans doublon. Aucun jeton dans les réponses ni dans les journaux.

**Corrigé en [phase 3](#bilan-de-la-phase-3).** Une collecte sur une période courte recalculait le délai et les compteurs à 7 et 30 jours sans les publications qui précèdent, puis remplaçait les valeurs déjà enregistrées.

## Bilan de la phase 5

Réalisée le 28 décembre 2026 : ajout et reconnexion d’une page via Facebook, diagnostic des jetons, rappel avant l’échéance.

**Essai de l’adresse de retour.** Le 28 décembre 2026, avec l’application « Vinany - Collecte publications » en mode développement et un compte qui y a un rôle, Meta a redirigé en HTTP vers `http://localhost:5173/vinany/facebook/retour`, avec `code` et la valeur `state` transmise. Le HTTPS local n’est donc pas nécessaire pour le pilote. Meta [réserve cette tolérance](https://developers.facebook.com/blog/post/2018/06/08/enforce-https-facebook-login/) aux applications en développement : une ouverture publique demandera HTTPS.

| Choix | Effet |
| - | - |
| Tentative | Gardée dans la session du serveur, dix minutes, une seule fois, cinq au plus par session. La déconnexion et l’arrêt du serveur l’effacent. |
| Jeton de la personne | Sert à lister les pages, jamais enregistré. Seul le jeton de chaque page choisie est chiffré en base. |
| Reconnexion | Seule la page visée est proposée. Une page supprimée entre-temps n’est pas recréée. |
| Page déjà enregistrée | Affichée mais non cochée. Son jeton ne change que sur demande. |
| Droits exigés | Avec Facebook : `pages_read_engagement`, `pages_read_user_content` et `read_insights`, sinon refus. Un jeton saisi reste accepté, avec le droit manquant affiché. |
| Diagnostic | Demandé avec l’application configurée, puis avec le jeton lui-même. Un jeton d’une autre application peut donc être diagnostiqué. Si Meta refuse, l’état reste `PARTIEL`. |
| Échéances | L’expiration et la fin d’accès aux données sont distinctes. Un jeton sans échéance annoncée peut perdre l’accès aux données. Le rappel suit la première des deux dates. |
| Schéma | `05_fin_acces_donnees.sql` ajoute `date_fin_donnees` à `acces_facebook`. À appliquer avant de démarrer cette version. |

Vérifié par 142 tests Java et 36 tests Vue, puis dans le navigateur avec un serveur Meta simulé : ajout de plusieurs pages, droit manquant, annulation. Essai réel en lecture seule du diagnostic avec les jetons e-Fanamby et VDFI, sur une base de test : état `VALIDE`, quatre droits accordés, aucune expiration annoncée, fin d’accès aux données le 28 mars 2027. Aucun jeton dans les réponses ni dans le journal.

**Reconnexion réelle.** Le 28 décembre 2026 à 08:48, Nomena a reconnecté VDFI depuis sa fiche, sans copier de jeton. Le jeton enregistré a été remplacé, l’état est passé de `PARTIEL` à `VALIDE` avec les quatre droits, et la fin d’accès aux données est fixée au 28 mars 2027. Les 1 545 publications et les 3 modèles n’ont pas changé. Aucun jeton dans le journal. L’ajout réel d’une nouvelle page par ce moyen reste à essayer.

## Transition depuis le tutoriel

Le [tutoriel actuel](https://docs.google.com/document/d/1eoEj6O8WRvc27uwUNv0by7wk5qcgjOKPams_406FI70) distingue le jeton utilisateur, son extension et le jeton de page. Conserver cette distinction côté serveur. L’étape 9 du document décrit encore le fichier `.env`. La révision étudiée dispose aussi d’un formulaire dans Collecte. Le pilote conserve la saisie manuelle pour démarrer vite et enregistrer une page. Facebook Login évite ensuite de manipuler ces secrets.

| Tutoriel actuel | Parcours avec Facebook Login |
| - | - |
| Étapes 1 et 2, compte développeur et application | Le responsable du pilote configure une application Meta commune, les rôles de test, les domaines et les URL de retour autorisées. |
| Étapes 3 à 5, Explorateur Graph et permissions | L’utilisateur choisit « Ajouter une page », puis accorde les autorisations dans Facebook. |
| Étapes 6 et 7, extension et liste des pages | Spring échange le code, obtient le jeton utilisateur étendu et parcourt les pages accessibles. Vue reçoit les noms et identifiants. |
| Étape 8, débogueur | La fiche de page présente les résultats du diagnostic et la date du contrôle. |
| Étape 9, copie et redémarrage | Une confirmation enregistre les pages sélectionnées. Elles apparaissent dans le sélecteur sans redémarrage. |

## Saisie manuelle

Réutiliser la vérification actuelle, qui compare l’identifiant renvoyé par `/me` à celui de la page. Elle s’applique au démarrage rapide, à `POST /pages` et au renouvellement par `PUT /pages/{id}/acces`. Un renouvellement exige le même identifiant Facebook et ne remplace l’ancien jeton qu’après succès.

Un jeton de courte durée [expire en quelques heures](https://developers.facebook.com/docs/facebook-login/guides/access-tokens/get-long-lived/). La collecte de 1 722 publications du 27 décembre a duré environ 36 minutes. Si le jeton expire pendant la pagination ou le traitement, arrêter la tâche, laisser l’historique intact et demander un nouveau jeton. Conseiller un jeton longue durée avant d’enregistrer une page.

Un jeton créé avec une autre application Meta reste utilisable pour la collecte. Son diagnostic passe par le jeton lui-même, voir le [bilan de la phase 5](#bilan-de-la-phase-5). Il reste partiel si Meta le refuse.

## Séquence d’autorisation

L’identité Vinany est déjà établie. Le [parcours Facebook Login](https://developers.facebook.com/docs/facebook-login/guides/advanced/manual-flow/) autorise l’accès aux pages. Il ne modifie ni le compte connecté ni son mot de passe.

```mermaid
sequenceDiagram
    actor U as Utilisateur
    participant V as Vue
    participant S as Spring
    participant M as Meta
    participant DB as PostgreSQL
    U->>V: Ajouter une page via Facebook
    V->>S: POST /facebook/autorisation
    S-->>V: URL de consentement avec state
    V->>M: Ouvrir le consentement
    M-->>S: Retour avec code et state
    S->>S: Vérifier session, state et durée
    S->>M: Échanger le code et lister les pages
    M-->>S: Pages et jetons
    S-->>V: Redirection sans secret
    V->>S: GET /facebook/choix/{ref}
    S-->>V: Noms et identifiants
    U->>V: Choisir les pages
    V->>S: POST /facebook/choix/{ref}/confirmer
    S->>M: Vérifier chaque page
    S->>DB: Enregistrer les jetons chiffrés
    S-->>V: Bilan par page
```

1. Spring crée une tentative courte et à usage unique avec `state` aléatoire lié au compte, à la session, à l’action et au rattachement visé en cas de reconnexion. Accepter plusieurs tentatives indépendantes pour deux onglets. Fixer l’URL de retour côté serveur.

2. Au retour, vérifier l’état, la durée, la session et l’usage unique avant d’échanger le code. Si la personne refuse ou change de compte, annuler cette tentative. Rediriger vers une URL propre sans code ni jeton. Filtrer les paramètres sensibles des journaux.

3. Le serveur obtient le [jeton utilisateur longue durée](https://developers.facebook.com/docs/facebook-login/guides/access-tokens/get-long-lived/) puis interroge [la liste des pages](https://developers.facebook.com/docs/pages-api/getting-started/) avec `/me/accounts?fields=id,name,tasks,access_token` et suit la pagination. Conserver les secrets uniquement dans le contexte serveur temporaire protégé. Ne jamais envoyer les réponses Graph brutes à Vue.

4. Confirmer seulement les pages proposées pour cette tentative et ce compte. Vérifier l’application émettrice, l’identité de la page, la validité et les droits utiles. Écrire chaque rattachement validé dans sa propre transaction. Si la page existe déjà sans être enregistrée dans ce compte, l’enregistrer avec son historique. Renvoyer les succès et erreurs par page, sans doublon lors d’une répétition.

5. Détruire le contexte provisoire après confirmation, abandon ou expiration. Pour une reconnexion, exiger le même ID Facebook et remplacer le jeton seulement après vérification complète. Une nouvelle autorisation sur une autre page ne modifie pas la première.

## Permissions et diagnostic

Reprendre les quatre permissions de l’étape 4 comme point de départ. Le pilote doit confirmer chaque capacité avec une page autorisée. Une identité correcte sur `/me` ne garantit pas l’accès aux mesures.

| Usage | Permission à valider | Preuve attendue |
| - | - | - |
| Pages | `pages_show_list` | Les pages autorisées apparaissent, y compris après pagination. |
| Publications | `pages_read_engagement` | Lecture de [publications](https://developers.facebook.com/docs/graph-api/reference/page/feed/) et de leurs médias pour la bonne page. |
| Commentaires | `pages_read_user_content` et droits associés | Le [compteur de commentaires](https://developers.facebook.com/docs/graph-api/reference/object/comments/) distingue zéro, accès refusé et absence de mesure. |
| Mesures | `read_insights`, `pages_read_engagement` et tâche d’analyse | Valider dans [Insights](https://developers.facebook.com/docs/graph-api/reference/insights/) les métriques `post_media_view` et `post_reactions_by_type_total` sur plusieurs types de publications. |

Le tutoriel évoque `business_management` en dépannage. Ne l’ajouter qu’après avoir établi qu’un cas de page gérée par une entreprise le nécessite. Si la liste est vide, vérifier d’abord les pages consenties, le rôle et les tâches disponibles.

La fiche utilise [`/debug_token`](https://developers.facebook.com/docs/graph-api/reference/debug_token/) avec l’autorisation serveur de l’application émettrice. Montrer l’ID et le nom de page, l’application, la validité, les permissions accordées et manquantes, la dernière vérification, l’émission, l’expiration du jeton et la fin d’accès aux données si disponibles. Distinguer « sans échéance annoncée » et « information indisponible ». Ne pas fixer la durée à 90 jours.

| Situation | Réaction prévue |
| - | - |
| Page non enregistrée | Vérifier le jeton au lancement. Aucun rappel ni contrôle ultérieur, car il n’est pas conservé. |
| Diagnostic partiel | Afficher l’identité confirmée et la date du contrôle. Indiquer que les permissions et l’échéance ne sont pas vérifiables. |
| Autorisation valide | Permettre la collecte et proposer une nouvelle vérification à la demande. |
| Échéance connue | Afficher un rappel 14 jours avant, puis proposer « Reconnecter ». L’échéance vient de Meta. |
| Jeton révoqué ou droit requis manquant | Interrompre les nouveaux appels concernés. Afficher le droit manquant et conserver l’historique. Demander un nouveau jeton ou une réautorisation via Facebook. |
| Réseau indisponible ou quota atteint | Dater le dernier succès, signaler le contrôle incomplet, différer les nouvelles tentatives. Ne pas invalider le secret sur cette seule erreur. |

## Version Graph API

Cibler la [v27.0](https://developers.facebook.com/documentation/development/graph-api/changelog/version27.0), publiée le 4 novembre 2026. La v21.0 s’arrête le [21 janvier 2027](https://developers.facebook.com/documentation/development/graph-api/changelog). La copie de travail appelle déjà la v27.0 dans `FacebookGraphApiService`. Ce changement n’est pas encore enregistré dans Git et attend une collecte de contrôle.

Remplacer la constante par `META_GRAPH_VERSION`, avec `v27.0` par défaut. Utiliser la même version pour les appels Graph, l’échange du code et la fenêtre de consentement. Refuser au démarrage une valeur qui ne suit pas le format `vNN.N`.

| Appel utilisé | Champs ou métriques | Contrôle en v27.0 |
| - | - | - |
| `/{page}/posts` | Message, mentions, pièces jointes, sous-pièces jointes | Même nombre de publications et mêmes types sur une période de référence |
| `/{publication}/insights` | `post_media_view`, `post_reactions_by_type_total` | Valeurs présentes pour photo, album, vidéo et lien |
| `/{publication}/comments` | `summary.total_count` avec `filter=stream` | Zéro distinct d’un refus d’accès |
| `/{video}` | `length`, `title`, `live_status` | Durée et titre présents |
| `/me` | `id`, `name` | Identité de la page |

Les notes de version v22.0 à v27.0 ne signalent aucun changement sur ces appels. La [collecte de contrôle](#bilan-de-la-phase-0) le confirme. Comparer une courte période aux publications déjà en base. Les compteurs peuvent augmenter entre deux collectes, contrairement aux caractéristiques du texte et du média.

## Configuration du pilote

Ces variables concernent le poste local. Déclarer côté serveur `META_APP_ID`, `META_APP_SECRET`, `META_REDIRECT_URI`, `META_GRAPH_VERSION`, `VINANY_TOKEN_KEY_ID` et `CSV_OUTPUT_DIR`. Résoudre la clé active et les anciennes clés depuis un stockage de secrets externe. Réserver `.env` au développement local et documenter les noms sans valeurs sensibles dans `.env.example`. Valider la configuration du pilote au démarrage. Sans `META_APP_ID` ni `META_APP_SECRET`, masquer l’ajout via Facebook et garder la saisie manuelle.

L’URL de retour locale est `http://localhost:5173/vinany/facebook/retour`. Les [règles de sécurité de Meta](https://developers.facebook.com/docs/facebook-login/security/) prévoient HTTPS pour les redirections. L’essai du 28 décembre 2026 confirme que HTTP fonctionne en local, voir le [bilan de la phase 5](#bilan-de-la-phase-5). Procédure pour le refaire :

1. Déclarer cette URL dans l’application Meta commune.

2. Ouvrir la fenêtre de consentement avec un compte ayant un rôle dans l’application.

3. Vérifier que Meta redirige vers l’URL locale avec `code` et `state`. Une page d’erreur de Vinany suffit à ce stade. Ne pas copier le code dans un document ou une capture.

Si Meta refuse HTTP, refaire l’essai en HTTPS local avec un certificat de développement sur Vite. Si ce second essai échoue, revoir le maintien de Facebook Login dans le pilote. La saisie manuelle n’en dépend pas.

 Aucun secret dans les variables `VITE_*`.

# 5. Services et modèles Weka

## Bilan de la phase 3

Réalisée le 28 décembre 2026 : données, fichiers et tâches séparés par page, démarrage rapide, suppression complète.

| Choix | Effet |
| - | - |
| Accès aux données | Chaque lecture, écriture, export et suppression filtre par rattachement. La restriction de la phase 2 est levée. |
| Démarrage rapide | `POST /collecte/rapide`. Le jeton non enregistré reste en mémoire et disparaît avec la tâche. |
| Compteurs à 7 et 30 jours | Calculés avec les dates des 32 jours précédents, puis la dernière publication connue en base. Une période courte donne les mêmes valeurs qu’une période complète. |
| Suivi des tâches | Table `execution`, lue par `GET /collecte/progression` pour la page active. `GET /executions/{id}` n’a pas été nécessaire. |
| Double lancement | Un index unique n’autorise qu’une tâche active par page, sinon 409. Il remplace la clé d’idempotence. |
| Interruption | Sans signe de vie pendant deux minutes, la tâche est abandonnée et ne peut plus écrire. |
| Fichiers | Un dossier par page, `output/{rattachement}/`, avec un nom horodaté par collecte plutôt qu’un dossier par exécution. |
| Modèles | Rattachés à la page et à l’exécution, avancés de la phase 4. Création par l’API retirée, modification limitée au nom, programme autonome `WekaFacebookClassification` supprimé. |
| Migration 04 | Rejouable, valable aussi pour une installation neuve. Elle ne touche plus à `configuration_facebook`, vidée à l’enregistrement d’un jeton. |

Vérifié par 113 tests Java et 23 tests Vue, puis dans le navigateur avec un serveur Meta simulé. Sur une copie de la base de travail, les 1 545 publications gardent la même empreinte après 04, et les prédictions et conseils essayés sont identiques à ceux de la phase 2. Essai réel en lecture seule sur VDFI, du 12 novembre au 5 décembre 2026 : 16 publications relues, aucune ligne créée, compteurs inchangés, aucun jeton dans le journal ni dans les tables utilisées.

## Bilan de la phase 4

Réalisée le 28 décembre 2026 : entraînement en tâche de fond, choix d’une version par cible, conseils calculés avec les modèles affichés. Aucun changement de schéma.

| Choix | Effet |
| - | - |
| Entraînement | `POST /entrainement/lancer-async` répond 202. L’état se lit avec `GET /entrainement/progression` et se retrouve en revenant sur l’écran. La route synchrone garde son format. |
| Capacité | Un seul calcul à la fois sur le serveur, car il occupe déjà le processeur. Les autres pages attendent. |
| Exécution partielle | Une cible sans modèle n’empêche pas d’enregistrer les autres. Son modèle précédent, s’il existe, reste le dernier. |
| Fiche des modèles | Algorithme, verdict, volume, seuils, rapport et empreinte du schéma remplis à l’entraînement. Un modèle jamais vérifié l’est à la première lecture de la liste. |
| Reproductibilité | Version de l’encodage et empreinte du jeu d’apprentissage dans `execution`. Le CSV reste unique par page et réécrit à chaque entraînement, car une page n’a qu’une tâche à la fois. |
| Choix des versions | `ModelesPage` résout les trois cibles en une lecture, pour la prédiction et les conseils. La version utilisée figure dans `modele` pour chaque cible. |
| Refus | 404 pour un modèle supprimé ou d’une autre page, 422 pour une autre cible ou un ancien format. Un dernier modèle des vues illisible rend seulement cette cible indisponible. |
| Conseils | `GET /recommandation/objectifs` fournit les classes et les identifiants à renvoyer. Les mesures sont classées avec les tranches du modèle retenu, plus avec les classes enregistrées. |
| Objectif sans modèle | Refusé avec une explication. Il était auparavant ignoré dans le score. |

Vérifié par 121 tests Java et 29 tests Vue, puis dans le navigateur sur une copie de la base de travail et une page Meta simulée. Avec les modèles par défaut, 22 appels de prédiction et de conseils donnent les mêmes réponses qu’en phase 3. Un réentraînement sur les 1 545 publications de VDFI, en 22 secondes, redonne les mêmes verdicts, seuils et rapports que les trois modèles d’origine. Aucun appel réel à Meta n’a été nécessaire.

L’écart sur les vues entre la prédiction et les conseils est conservé, comme prévu. La branche `feat/modeles-dynamiques` devra adapter le classement par tranches fixes avant sa fusion.

## Traitements par page

| Composant actuel | Évolution proposée |
| - | - |
| `FacebookConfigService` et `FacebookGraphApiService` | Remplacer le singleton et le cache global par un contexte d’accès passé à chaque appel, avec la page et le jeton. Ce jeton vient de la base ou de la saisie. Figer l’identité de page de la tâche. Ne jamais changer de page en cours de pagination. |
| `CollecteController`, `CollecteService` et `CollecteProgressService` | Retourner un ID d’exécution, persister les étapes et isoler les compteurs. Un clic sur « Réinitialiser » efface la vue de l’utilisateur sans annuler le travail. |
| `FacebookEncoderService` et `ClassesFacebook` | Conserver UTC, heure locale, âge minimal, compteurs à 7 et 30 jours et distinction entre zéro et valeur absente. Recalculer les classes sur l’historique du seul rattachement. |
| Dépôts JPA, services CRUD et spécifications | Appliquer le filtre obligatoire de propriété avant recherche, pagination, détail, modification, export et suppression. Refuser le déplacement d’une ligne entre pages. Régénérer les exports côté serveur depuis les ID autorisés. |
| `WekaEntrainementService` | Lire les lignes du rattachement par date puis ID, générer une entrée immuable par exécution et enregistrer le rapport par cible. Remplacer la variable globale `dernierResultat` par une lecture bornée. |
| `SimulationService` et `RecommandationService` | Partager un résolveur de versions limité au compte, à la page et à la cible. Remplacer les requêtes JDBC globales dans toutes les méthodes, y compris les classes et descriptions. |
| `DefaultColumnVisibilityService` | Lire les valeurs par défaut du fichier et les choix du compte dans `preference_colonnes`. Supprimer l’écriture et la surveillance périodique du fichier. |
| `WekaFacebookClassification` | Restreindre le programme autonome à un usage hors ligne isolé ou lui imposer le même contrat d’import contrôlé. Interdire l’écriture directe dans le catalogue partagé. |

## Cycle des exécutions

Une demande acceptée passe de `EN_ATTENTE` à `EN_COURS`, puis à `TERMINE`, `PARTIEL` ou `ERREUR`. Vue transmet une clé d’idempotence stable par lancement. Le serveur impose son unicité par rattachement et type de tâche, renvoie l’exécution existante en cas de double clic et refuse une réutilisation avec des paramètres différents. Une nouvelle tâche concurrente sur le même rattachement reçoit le statut 409 avec le lien de suivi autorisé. Une tâche distincte sur une autre page attend une place si l’exécuteur est saturé.

Isoler les appels réseau de la transaction de sauvegarde. Confier les écritures couplées à un service transactionnel distinct pour couvrir aussi le chemin asynchrone. Une pagination interrompue avant validation laisse le dernier historique intact. Conserver les compteurs de publications ignorées et leurs motifs. Un échec d’export après sauvegarde ne doit pas annoncer l’annulation des données déjà validées.

Au redémarrage, détecter les tâches abandonnées grâce au dernier signe de vie et à un bail de traitement. Empêcher une ancienne tâche d’écrire après reprise. Ne jamais relancer silencieusement un entraînement terminé. Une collecte sur page non enregistrée ne peut pas reprendre seule, car son jeton a disparu. Après une interruption, permettre un nouvel essai explicite et vérifier les doublons.

Stocker les fichiers hors du dépôt dans `{racine}/{rattachement}/{execution}/`. Écrire un fichier temporaire, le valider puis le publier sous son nom final. En cas de fichier absent, périmé ou invalide, arrêter l’apprentissage. La lecture implicite du CSV commun disparaît du pilote. Réserver le CSV de démonstration à un jeu de test isolé.

## Versions de prédiction

**Décision validée.** Pour chaque prédiction, l’utilisateur choisit indépendamment une version du modèle de réactions, de commentaires et de vues. Par défaut, chaque cible utilise son dernier modèle entraîné sur les données du compte et de la page active. Changer de page réinitialise les trois choix.

Un entraînement peut produire jusqu’à trois modèles. Afficher un sélecteur par cible avec l’option « Dernier », la date, l’algorithme, le volume et le verdict. Modifier une cible laisse les deux autres inchangées. Les versions retenues peuvent provenir d’entraînements différents.

Exemple fictif. L’entraînement 42 a produit les réactions et les commentaires. Les vues n’ont pas pu être entraînées. L’utilisateur souhaite comparer le modèle de réactions 39 au résultat actuel.

| Cible | Dernière version disponible | Choix de cette prédiction |
| - | - | - |
| Réactions | Entraînement 42 | Entraînement 39, choisi explicitement |
| Commentaires | Entraînement 42 | Dernier, donc 42 |
| Vues | Entraînement 41 | Dernier, donc 41, avec date affichée |

## Contrat de prédiction

Le corps existant de `POST /simulation/predire` accepte un champ facultatif `modelesParCible`. Par exemple, `{"typePost":"photo","modelesParCible":{"reactions_classe":381}}` fixe uniquement l’ID du modèle de réactions. Les autres cibles restent sur « Dernier ». Ne pas ajouter ces ID aux caractéristiques Weka.

```mermaid
flowchart TD
    A["Demande de prédiction"] --> B["Vérifier la session et la page"]
    B --> C{"Version choisie<br/>pour cette cible ?"}
    C -->|Non| D["Dernier modèle de la page"]
    C -->|Oui| E{"Même page, même cible<br/>et version lisible ?"}
    E -->|Non| F["Refus explicite"]
    E -->|Oui| G["Modèle choisi"]
    D --> H{"Modèle disponible ?"}
    H -->|"Non, vues"| I["Cible indisponible"]
    H -->|"Non, réactions ou commentaires"| J["Proposer un entraînement"]
    H -->|Oui| K["Calculer la prédiction"]
    G --> K
    K --> L["Résultat et versions utilisées"]
    I --> L
```

Appliquer ce choix séparément aux réactions, aux commentaires et aux vues.

Résoudre les cibles à la soumission, dans une même lecture cohérente, par `date_entrainement DESC NULLS LAST, id DESC`. Le verdict de fiabilité ne change pas le tri. Si la dernière version est illisible, demander une autre sélection ou un réentraînement. Un choix explicite étranger, incompatible ou indisponible ne déclenche aucune substitution silencieuse.

Conserver les réponses actuelles et ajouter à chaque cible `modeleId`, `entrainementId`, date, algorithme, version d’encodeur, verdict et tranches utilisées. Réactions et commentaires restent requis. Sans modèle de vues, afficher « indisponible ». Pour un modèle ancien sans en-tête, conserver sa fiche, expliquer l’incompatibilité et empêcher son exécution.

## Cohérence des recommandations

Les modes Recommander et Suggérer utilisent par défaut les dernières versions du rattachement. Figer leurs ID entre l’affichage des objectifs et le calcul. Si une version disparaît, demander de recharger les objectifs. Rapprocher les observations par rattachement et `fb_post_id` dans `FacebookSupportAnalysis`, puis classer les mesures avec les seuils des modèles retenus. Ne jamais associer deux résultats `findAll()` par position.

Préserver le seuil de cinq correspondances et la limite de trois profils en mode Recommander. Documenter l’écart existant sur les vues entre la simulation et l’optimisation inverse. Conserver les comportements par écran pour ce pilote, avec tests distincts. Reporter toute harmonisation et tout changement d’algorithme à l’étude des performances.

# 6. Interfaces Vue

## Parcours du pilote

| Écran | Interaction attendue | Cas à traiter |
| - | - | - |
| Accueil public | Présenter Vinany, puis « Créer un compte » et « Se connecter ». Réutiliser la section principale de `HomeView`. | Session déjà active : ouvrir l’espace connecté. Lien vers l’information sur les données. |
| Inscription et connexion | Créer un identifiant et un mot de passe, puis ouvrir sa session Vinany. | Doublon d’identifiant, refus de connexion, session expirée, déconnexion, mot de passe provisoire à remplacer. |
| Première connexion | Proposer le démarrage rapide et « Mes pages » au même niveau. | Aucun modèle ni publication. Expliquer où trouver l’identifiant et le jeton. |
| Mes pages | Lister les pages du compte, enregistrées ou non. Ajouter avec un identifiant et un jeton ou via Facebook, renommer l’alias et ouvrir la fiche. | Première visite, consentement annulé, liste vide, page déjà liée, sélection partiellement validée. |
| Fiche de page | Voir le nom officiel, l’ID, les droits, les échéances et l’état. Vérifier, renouveler le jeton, l’oublier ou supprimer la page. Pour une page non enregistrée, proposer « Enregistrer cette page ». | Distinguer refus, révocation, quota et diagnostic indisponible. Ne pas exposer le secret. |
| Navigation | Placer le sélecteur près du nom Vinany dans `GenesisTopNavbar` et `GenesisSideNavbar`, disponible aussi dans le menu mobile. Signaler les autres pages par un badge « Non enregistrée ». | Afficher le nom et l’ID si deux pages portent le même nom. Sans page, proposer « Démarrer une collecte » et « Ajouter une page ». |
| Collecte | Page enregistrée : afficher la page, le diagnostic court, les dates et la progression. Page non enregistrée ou nouvelle : afficher l’identifiant, le jeton, les dates et l’option « Enregistrer cette page ». Adapter `CollecteConfigForm` à ce second cas. | Bloquer un lancement impossible, conserver les résultats de la page d’origine et permettre de retrouver le suivi. |
| Entraînement | Afficher la page, le volume, la période, l’état et le rapport de chaque exécution. | Historique vide, tâche déjà active, cible insuffisante ou modèle incompatible. |
| Prédiction | Un sélecteur par cible au-dessus du brouillon, retour individuel à « Dernier », versions effectivement utilisées dans les résultats. | Afficher le verdict des trois cibles, y compris les vues. Ne pas masquer un avertissement lorsque la probabilité est élevée. |
| Compte | Changer le mot de passe, supprimer le compte. | Mot de passe incorrect, tâche en cours. |
| Conseils et données | Objectifs des modèles actifs, listes, détails et exports limités à la page. | À chaque changement, vider les résultats précédents et invalider les liens et choix devenus étrangers. |

## État et navigation

Créer les magasins Pinia `useSessionStore` et `usePageActiveStore`. Initialiser Pinia avant les gardes du routeur dans `main.ts`. Au chargement, lire `/auth/moi` puis `/pages`. Sans session, seules les routes `/`, `/connexion`, `/inscription` et `/donnees-personnelles` s’affichent. Toute autre adresse mène à la connexion, puis revient à l’écran demandé. Avec une session, `/` ouvre `/home`. Mémoriser seulement l’ID du rattachement par compte dans `sessionStorage`. Si le choix est absent, ouvrir la page dont la date de dernière utilisation est la plus récente. Un changement dans un onglet ne modifie pas les onglets déjà ouverts. Après suppression de la page active, appliquer la même règle aux pages restantes.

La session Vinany est commune aux onglets du même navigateur. Seule la page active est propre à l’onglet. Une session expirée renvoie à la connexion avec un message. En cas de changement de compte ou de déconnexion, purger les états, les brouillons et les caches des onglets concernés. Deux comptes de test nécessitent deux profils de navigateur distincts.

Centraliser le transport HTTP de `services/api.ts` et des clients Axios métier. Couvrir aussi les trois exports qui utilisent `fetch`. Aujourd’hui, `services/api.ts` transforme une erreur HTTP en réponse ordinaire. Intercepter les statuts 401 avant cette conversion. Préserver les formats de réponse. Lors d’un changement de page, arrêter le suivi local, annuler les lectures en attente et ignorer les réponses tardives dont le rattachement ne correspond plus. Ne pas annuler la tâche serveur.

Adapter `router/routes.ts`, `config/navigations.ts`, la page d’accueil, `useCollecte`, `useEntrainement`, `useSimulation`, `useRecommandation` et les modèles TypeScript. Retirer les champs binaires des formulaires et des exports. Respecter `DESIGN_SYSTEM.md`, les thèmes clair et sombre, les traductions, le clavier et les messages accessibles.

# 7. Tests et non-régression

## Jeux de référence

Préparer une base de test distincte et des réponses Graph simulées. Alice gère A et B. Bruno gère aussi A, avec un jeton différent. Prévoir un compte sans rôle Meta et un historique ancien mélangeant lignes attribuables et cas ambigus. Pour les données réelles, attendre la fin des traitements et utiliser une copie protégée autorisée.

| Scénario | Vérification automatisée ou manuelle | Preuve de réussite |
| - | - | - |
| Installation et reprise | PostgreSQL neuf, copie ancienne, migration interrompue et restauration | Volumes réconciliés, aucune association erronée, restauration éprouvée. |
| Conventions et Swagger | Relire le code ajouté et ouvrir `/v3/api-docs` avec une session | Toutes les nouvelles routes sont décrites avec leurs erreurs. Aucun secret dans les exemples ni les réponses. |
| Tables de référence | Installation neuve et migration, valeur inconnue, suppression d’une valeur utilisée | Mêmes valeurs dans les deux cas. PostgreSQL refuse la valeur inconnue et la suppression. |
| Sessions | Inscription, doublon, connexion, déconnexion, session expirée et CSRF manquant | Pas de session réutilisable après sortie. Les écritures non autorisées échouent. |
| Accès sans session | Ouvrir l’accueil, puis appeler chaque route métier, export et page Swagger sans cookie | Seuls l’accueil, l’information sur les données et les écrans de connexion s’affichent. L’API répond 401. |
| Mot de passe | Changement, ancien mot de passe faux, réinitialisation par commande avec une session ouverte | Remplacement imposé après réinitialisation. Les anciennes sessions sont refusées. |
| Démarrage rapide | Jeton valide, jeton d’une autre page, double clic, seconde collecte, deux pages différentes, arrêt du serveur | Un rattachement par page. Aucun mélange. Jeton absent de la base, des journaux, des réponses et des messages d’erreur. |
| Passage en page enregistrée | Option cochée au lancement, enregistrement ultérieur, ajout via Facebook, oubli du jeton | Même identifiant interne, mêmes publications et modèles. Jeton chiffré puis effacé. |
| Suppression | Page de Bruno liée aussi à Alice, tâche active, suppression du compte, échec d’effacement d’un fichier | Aucune ligne ni aucun fichier restant pour la cible. Données d’Alice intactes. Refus 409 pendant une tâche. |
| Dernière page utilisée | Choisir B, se déconnecter puis se reconnecter, ouvrir deux onglets, supprimer B | B s’ouvre à la reconnexion. Les onglets ouverts gardent leur page. Après suppression, la page précédente s’ouvre. |
| Colonnes visibles | Alice modifie une liste, Bruno ouvre la même, Alice rétablit les valeurs par défaut | Affichage de Bruno inchangé. Fichier commun non modifié. |
| Version Graph | Même période courte collectée en v27.0 et comparée à la base | Publications, types et caractéristiques identiques. Métriques présentes. |
| Retour Facebook en local | Consentement réel avec l’URL `localhost`, en HTTP puis en HTTPS si nécessaire | Retour reçu avec `code` et `state`, ou refus de Meta consigné avec la décision prise. |
| Autorisation Meta | Accès accepté, refus, retour expiré ou répété, mauvais compte, choix hors liste | Seules les pages autorisées sont écrites. Aucun jeton dans Vue, les URL de retour ou les journaux. |
| Rotation des secrets | Nouveau jeton rejeté, changement de clé, clé absente et secret altéré | Pas de remplacement partiel ni de lecture en clair. Conservation des autres accès. |
| Cloisonnement | Deux comptes sur A, lecture par ID, écriture, recherche, export, rapport, binaire et progression | Aucun contenu de l’autre compte. Un même post sur A est autorisé une fois par rattachement. |
| Onglets et concurrence | A en collecte, B en consultation, réponses retardées, double clic et redémarrage | Les tâches gardent leur page. Les résultats tardifs ne remplacent jamais l’écran courant. |
| Collecte | Importer deux fois, y compris dates proches de minuit, première publication, fenêtres 7 et 30 jours, mesure absente et zéro | Aucun doublon. Comptages, fuseau, avertissements et valeurs encodées conformes à la référence. |
| Weka | Jeu constant, seuils par page, CSV manquant, modèle historique sans en-tête, entraînement partiel | Aucun repli sur un autre jeu. Date, cible, version, verdict et résultats reproductibles à tolérance fixée. |
| Choix de modèle | Mélanger les versions 39, 42 et 41, puis remettre les réactions sur « Dernier ». Tester aussi les égalités de date, les cibles incorrectes, une page étrangère et les vues absentes. | Seules les réactions passent de 39 à 42. Les commentaires restent sur 42 et les vues sur 41. Les ID utilisés figurent dans la réponse. Refus explicite pour un choix invalide. |
| Recommandations | Désordonner les lignes, retirer une paire, changer les seuils et tester quatre puis cinq correspondances | Les groupes restent justes, les tranches sont cohérentes et la limite des profils est respectée. |

## Exécution de la recette

1. Établir le point de départ sur la révision à livrer, avant modification. Utiliser Java 21 et une base dédiée. Depuis `Vinany/`, lancer `sh ./mvnw test` puis `sh ./mvnw package`. Ajouter les tests de sécurité Spring, d’intégration PostgreSQL et les simulations HTTP de Meta.

2. Depuis `VinanyWebapp/` dans une copie de travail isolée, lancer `npm ci`, `npm run test:unit -- --run`, `npx vue-tsc --noEmit -p tsconfig.vitest.json` et `npm run build`. Conserver la couverture des tests actuels en déplaçant les scénarios de configuration vers le démarrage rapide et « Mes pages ».

3. Rejouer dans le navigateur les parcours complets sur ordinateur et mobile, clair et sombre. Vérifier la console, les appels et les téléchargements. Ne pas capturer de secrets. Tester deux onglets et deux profils indépendants.

4. Après validation des simulations, organiser une recette Meta avec des comptes et pages autorisés. Consigner séparément les droits réellement obtenus, les métriques reçues et les cas simulés. Tester séparément la saisie manuelle et Facebook Login. Un essai simulé seul ne valide aucun des deux.

Les tests de continuité Weka comparent les mêmes entrées, modèles et caractéristiques. Ils ne démontrent pas une amélioration prédictive. Garder l’analyse des verdicts `NON_FIABLE` dans un chantier distinct, avec effectifs, référence majoritaire ou récente, précision chronologique, stabilité par bloc et tranches.

# 8. Phases et critères

## Ordre de réalisation

| Phase | Travaux et dépendances | Critère de sortie |
| - | - | - |
| 0. Préparation | Sauvegarder et inventorier les données, confirmer la v27.0 par une courte collecte et l’enregistrer dans Git avant le 21 janvier 2027. | Sauvegarde restaurée en environnement isolé, référence Weka disponible et collecte v27.0 comparée. |
| 1. Comptes | Ajouter le schéma utilisateur, Spring Security, le proxy Vite, l’accueil public, l’inscription, la connexion, le mot de passe et les colonnes par compte. Fermer par défaut les routes métier tant que leur périmètre n’est pas assuré. | Session, CSRF, déconnexion, réinitialisation et refus d’accès vérifiés. |
| 2. Pages et jetons | Créer les rattachements, enregistrés ou non, le chiffrement, « Mes pages », la fiche et le sélecteur. | Deux comptes rattachent la même page indépendamment. Renouvellement contrôlé et refus sans fuite. |
| 3. Historique et collecte | Migrer une copie, isoler les fichiers, les requêtes et les exécutions, livrer le démarrage rapide, adapter les listes, les exports et la suppression. | Reprise réconciliée, double collecte sans doublon, jeton non enregistré introuvable après la tâche, aucun accès croisé. |
| 4. Modèles et conseils | Adapter Weka, les versions, la prédiction et les recommandations. Vérifier les anciens formats et les contrats publics. | Trois choix indépendants et reproductibles, versions utilisées visibles, exécution partielle gérée et page vide isolée. |
| 5. Facebook Login | Tester d’abord les rôles Meta et l’URL de retour en `localhost`. En cas de succès, brancher l’autorisation et le diagnostic complet. | Résultat de l’essai `localhost` consigné. Ajout et reconnexion d’une page sans copier de jeton. |
| 6. Recette du pilote | Rejouer la matrice complète et les parcours réels avec Meta. Répéter la bascule et son retour arrière. | Permissions et métriques confirmées, écarts expliqués, aucun défaut bloquant d’isolation ou de perte de données. |
| 7. Livraison et guide | Produire le nouveau guide sur la version validée, puis effectuer la migration contrôlée de la base locale au créneau convenu. | Guide relu par un participant, accès et volumes vérifiés après bascule. Ancienne version et sauvegarde disponibles selon la procédure de retour. |

Les phases 1 à 4 donnent un pilote utilisable sans configurer d’application Meta commune. Facebook Login vient ensuite comme moyen supplémentaire d’enregistrer une page.

## Nouveau guide utilisateur

**Livrable de fin d’implémentation.** Créer un nouveau document Google Docs en français, distinct du tutoriel historique. Utiliser des captures de la version réellement testée et des exemples anonymisés. N’afficher aucun secret ni code d’autorisation. Conserver le document initial comme référence.

1. Présenter les prérequis du pilote, les rôles et les droits nécessaires sur les pages.

2. Illustrer l’accueil, l’inscription, la connexion Vinany et le démarrage rapide. Montrer ensuite l’enregistrement d’une page, par jeton puis via Facebook, avec le résultat attendu à chaque étape.

3. Montrer comment lire les permissions et les échéances, vérifier un accès, renouveler un jeton, l’oublier et supprimer une page.

4. Suivre une collecte, contrôler les résultats, lancer un entraînement et interpréter le verdict par cible.

5. Changer de page ou d’onglet, sélectionner un ancien modèle pour les réactions et revenir à « Dernier » sans modifier les commentaires ni les vues. Vérifier les trois versions utilisées, consulter les suggestions et exporter les données.

6. Dépanner une page absente, un rôle manquant, un refus de permission, une session expirée, un jeton expiré pendant une collecte, un quota atteint et un modèle absent. Indiquer quand contacter le responsable du pilote.

Faire tester le guide par une personne qui découvre Vinany. Elle doit pouvoir lancer une première collecte avec un jeton fourni, enregistrer la page et retrouver ses modèles sans modifier de fichier de configuration. Avec Facebook Login, elle ne doit pas ouvrir l’Explorateur Graph. Ajouter une annexe réservée à l’exploitant pour la configuration de l’application Meta, les secrets, la réinitialisation d’un mot de passe, la migration et la restauration.
