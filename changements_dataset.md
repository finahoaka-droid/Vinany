# Vinany — Changements à apporter au dataset

**Base de l'analyse** : `features_facebook_encoded.csv` (110 posts) et les trois verdicts d'entraînement (réactions FIABLE ; commentaires et vues NON_FIABLE ; 111 posts). Les chiffres cités viennent de ces données et restent indicatifs : 110 posts, c'est peu.

**Légende**

| Étiquette | Signification |
|---|---|
| `FAIT` | déjà corrigé dans `Vinany_corrige.zip` |
| `CODE` | à modifier dans le code, puis recollecter et réentraîner |
| `DÉCISION` | choix à faire de votre côté, sans code obligatoire |
| `DONNÉE` | information à ajouter, à obtenir ou à saisir |

---

## A. Déjà fait

- **FAIT** — `heure_publication` et `jour_semaine` en heure locale (`Indian/Antananarivo`, UTC+3) au lieu de l'UTC. Les écarts en jours (`jours_depuis_dernier_post`, `nb_posts_7j`/`30j`) utilisent aussi les dates locales.
- **FAIT** — Une mesure absente (`NULL`) n'est plus lue comme 0 : elle n'entre plus dans le calcul des seuils de classes, et la ligne reçoit la classe `non_applicable`, écartée de l'entraînement.
- **FAIT** — Posts sans réactions ou commentaires ignorés avec avertissement (jamais de 0).
- **FAIT** — `fb_post_id` (anti-doublons) et `date_publication` (ordre chronologique).
- **FAIT** — Définition unique de `contient_lien_externe` (attachement **ou** lien dans le texte).

---

## B. Colonnes à changer

### B1. `ratio_image` : séparer « carré » et « pas de photo » — `CODE`, priorité 1

- **Fichiers** : `FacebookEncoderService`, `weka/FacebookEncoder` (`encodeRatioImage`), `WekaEntrainementService` (en-tête du CSV), modèle `DonneesFacebookEncoded`.
- **Problème** : la valeur 0 veut dire à la fois « photo carrée » (5 posts) et « pas de photo » (album, vidéo, lien, texte : 52 posts).
- **Pourquoi** : c'est la première variable que l'arbre utilise. Photos en portrait (ratio < −0,3) : médiane de **45,5 réactions** sur 30 posts ; autres photos : **10,5** sur 28 posts.
- **Quoi** : remplacer par trois colonnes 0/1 : `photo_portrait`, `photo_carree`, `photo_paysage` (pas de photo = 0 partout, c'est la référence).
- **Aussi** : calculer le format pour les vidéos (miniature de l'attachement) et pour la première photo des albums. Pour les albums, ajouter `media{image{height,width}}` aux sous-attachements dans `FacebookGraphApiService.getPosts()`.

### B2. Colonnes à retirer des modèles — `CODE`, priorité 2

**Moyen** : ajouter les noms dans `ModelQuality.ATTRIBUTS_EXCLUS` (une ligne). La base, le CSV et l'API ne changent pas ; la prédiction suit l'en-tête du modèle.

| Colonne | Raison |
|---|---|
| `type_post_evenement` | vaut 0 sur les 110 lignes |
| `contient_lien_externe` | même valeur sur 98 % des posts (2 posts diffèrent) |
| `nb_hashtags` | corrélé à 0,95 avec `nb_tags` : garder une seule des deux |
| `heure_publication`, `nb_posts_7j`, `nb_posts_30j`, `jours_depuis_dernier_post` | seules, elles donnent 49 % (sous la référence) ; les retirer n'a rien dégradé dans le test. À revérifier après la recollecte |

- **Objectif** : passer de ~26 à ~19 variables pour ~110 posts (moins de surapprentissage).
- **À garder** : `rang_post` reste dans le CSV (ordre chronologique) mais est exclu des modèles.

### B3. `type_post` : valeurs brutes de l'API — `CODE`

- **Problème** : le `default` du `switch` garde le `media_type` tel quel (`share`, `cover_photo`…).
- **Quoi** : regrouper toute valeur inconnue dans une modalité `autre`, et garder une seule modalité de référence (`texte`).

### B4. Emojis et longueur du message — `CODE`

- `message.length()` compte un emoji pour 2 caractères : utiliser `codePointCount`.
- La regex d'emoji oublie des symboles (U+2B50, U+23F0…) et en compte d'autres : étendre les plages.
- `contient_emoji` vaut 1 sur 87 % des posts, donc peu informatif : ajouter `nb_emojis`.

### B5. `jours_depuis_dernier_post` — `DÉCISION`

Le premier post reçoit la valeur 30 (plafond). C'est cohérent entre entraînement et prédiction, mais artificiel : voir C1 pour l'éviter.

---

## C. Collecte et qualité des lignes

### C1. Collecter 30 jours avant `since` — `CODE`, priorité 3

- **Problème** : les premiers posts d'une collecte ont `nb_posts_7j`/`30j` sous-estimés et `jours_depuis_dernier_post` à 30 par défaut. Ces valeurs sont fausses mais entrent dans l'apprentissage.
- **Quoi** : récupérer les posts de `[since − 30 jours, until]`, calculer les variables de rythme, puis ne garder que les posts de la période voulue. Sinon : retirer les 30 premiers jours de l'entraînement.

### C2. Volume de données — `DÉCISION`

110 posts donnent ~55 posts de test : erreur standard d'environ 6 points, et un verdict qui bascule sur un seul post (commentaires : échec de 0,35 point).
**Cible réaliste : 300 à 500 posts.** Allonger l'historique, ou ajouter des pages comparables avec une colonne `page`.

### C3. Posts trop récents — `DÉCISION`

`age-min-jours` vaut 7 (`application.yml`). Les réactions continuent de monter après 7 jours pour certains posts : 14 jours est plus stable, au prix de moins de posts récents.

### C4. Contrôles à faire après chaque collecte — `DÉCISION`

- nombre de lignes brutes = nombre de lignes encodées ;
- aucun doublon de `fb_post_id` ;
- part de `NULL` par colonne (`vues`, `reactions`, `commentaires`) ;
- médiane des réactions par tranche de 20 posts (pour repérer une rupture) ;
- le CSV d'entraînement correspond bien à la dernière collecte (la trace du 07/12 a 102 posts, le CSV fourni en a 110 : il vient d'une collecte plus ancienne).

---

## D. Variables à ajouter (expliquer la rupture récente)

Les 22 derniers posts ont tous 28 réactions ou moins (40 % avant), et 17 sur 22 sont publiés à 9 h ou 15 h UTC (12 h et 18 h à Madagascar) : une routine fixe est apparue.

| Variable | Type | Remarque |
|---|---|---|
| `post_booste` (sponsorisé ou non) | `DONNÉE` | le facteur caché le plus probable pour les vues et les réactions |
| `post_programme` (outil de programmation) ou publication automatique | `DONNÉE` | |
| `nb_abonnes` de la page à la collecte | `DONNÉE` | à suivre dans le temps ; la valeur n'est pas rétrospective |
| événement ou campagne en cours | `DONNÉE` | colonne simple 0/1 saisie à la main |

---

## E. Cibles (classes) à revoir

### E1. `commentaires_classe` — `DÉCISION`

59 posts sur 110 ont 0 commentaire (54 %). La classe « élevé » (3 ou plus) ne contient que 24 posts. Soit laisser cette cible de côté, soit la reformuler en « au moins un commentaire ». Le verdict actuel est instable.

### E2. Zone grise autour du seuil — `CODE`

20 posts sur 110 ont entre 22 et 34 réactions, autour du seuil de 27,5 : leur classe est presque un pile ou face. Les retirer de l'apprentissage (pas du test), ou faire répondre « incertain » à la prédiction.

### E3. Seuils fixés sur tout l'historique — `DÉCISION`

Après la rupture récente, des seuils absolus classent tous les posts récents en « faible ». À tester : classes relatives au niveau récent de la page (par exemple par rapport à la médiane des 20 posts précédents), ou pondération des posts récents. Dans un essai rapide, les classes relatives n'ont pas amélioré les résultats.

### E4. `vues_classe` — `DÉCISION`

Le dernier bloc de test est à 82 % contre 100 % pour la référence (posts récents tous ≤ 614 vues). Même cause que E3.

---

## F. Après tout changement

1. Vider les anciennes données (`TRUNCATE` des deux tables de données et de la table des modèles).
2. Relancer une collecte complète sur la nouvelle période.
3. Relancer `POST /entrainement/lancer`.
4. Comparer les verdicts, mais **ne pas ajuster les seuils de fiabilité** (3 points, 1,645, constance par bloc) pour faire passer un modèle.
5. Après 20 à 30 nouveaux posts, réentraîner : un verdict qui tient sur de nouveaux posts est la vraie confirmation.
