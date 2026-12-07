# Origine des colonnes de `donnees_facebook_brute`

Sources analysées : `FacebookGraphApiService`, `FacebookEncoderService`, `CollecteService`.

**Légende de l'origine**
- **API** : valeur fournie directement par l'API Graph de Meta (v21.0).
- **Code** : valeur calculée par ton backend Java.
- **API + code** : l'API fournit la donnée de base, le code la transforme.

| Colonne | Origine | Comment c'est obtenu |
|---|---|---|
| `id` | Base de données | Jamais renseigné dans le code, donc généré par JPA au `saveAll` (entité non vérifiée) |
| `longueur_message` | Code | `message.length()` sur le texte brut renvoyé par l'API. Un emoji compte pour 2 caractères (UTF-16) |
| `nb_hashtags` | Code | Regex `#\w+` sur le message. L'API ne fournit aucun compteur de hashtags |
| `nb_tags` | API + code | L'API renvoie `message_tags` (mentions), `countTags()` compte les éléments |
| `contient_lien_externe` | API | Vrai si un attachement a `media_type = "link"` avec une `url`. Ce n'est pas une regex sur le texte |
| `contient_emoji` | Code | `countEmojis(message) > 0` avec la regex `[\x{1F300}-\x{1FAFF}\x{2600}-\x{27BF}\x{1F1E6}-\x{1F1FF}]`. L'API ne détecte aucun emoji |
| `contient_question` | Code | `message.contains("?")` |
| `type_post` | API + code | `media_type` du premier attachement, converti : `album`, `video`, `photo`, `link` → `lien`, `event` → `evenement`. Sans attachement : `texte` |
| `ratio_image` | API + code | Largeur et hauteur de l'image (API), puis ratio simplifié par PGCD (ex. `16:9`). Seulement pour `photo` |
| `nb_photos_album` | API + code | Nombre de sous-attachements de type `photo`, seulement pour `album` |
| `duree_video` | API | Second appel `/{videoId}?fields=length`, en secondes |
| `longueur_titre_video` | API + code | Titre de la vidéo (même appel), puis `.length()`. Vaut 0 si pas de titre |
| `jour_semaine` | Code | `getDayOfWeek()` sur `created_time` (API) converti en heure locale, nom en français |
| `heure_publication` | Code | `getHour()` sur `created_time` converti en heure locale |
| `jours_depuis_dernier_post` | Code | Écart en jours avec le post précédent parmi les posts collectés. `null` pour le premier |
| `nb_posts_7j` | Code | Boucle sur les posts précédents de la liste collectée avec `diff <= 7` |
| `nb_posts_30j` | Code | Même boucle avec `diff <= 30` |
| `vues` | API | Métrique `post_media_view` de `/insights`, conservée seulement pour `video` et `album`, `null` sinon |
| `reactions` | API + code | Métrique `post_reactions_by_type_total` de `/insights`, puis le code additionne tous les types de réactions |
| `commentaires` | API | `/{id}/comments?summary=true`, champ `total_count` |
| `date_insertion` | Code | `LocalDateTime.now()` : date de la collecte, pas celle de la publication |

## Points d'attention

1. **Heure et jour en heure locale.** `created_time` est reçu en UTC (`+0000`). Il est converti dans le fuseau `app.collecte.fuseau-horaire` (par défaut `Indian/Antananarivo`, UTC+3) avant de calculer `heure_publication`, `jour_semaine` et les écarts en jours. `date_publication` reste stockée en UTC. Les lignes collectées avant ce changement sont corrigées par `sql/migration_2026-12-07_fuseau_local.sql`, puis il faut relancer l'entraînement.
2. **`contient_lien_externe` incohérent avec la simulation.** Le backend regarde l'attachement de type lien, le frontend (`useSimulation.ts`) détecte un `https://` dans le texte.
3. **Erreurs d'API transformées en zéros.** Si `/insights` échoue (permission ou métrique inconnue), `vues` et `reactions` valent 0 sans message d'erreur.
4. **Doublons.** Aucun identifiant de post Facebook n'est stocké et `saveAll` réinsère tout, donc deux collectes qui se chevauchent dupliquent les lignes.
5. **Effet de bord de la fenêtre de collecte.** `nb_posts_7j`, `nb_posts_30j` et `jours_depuis_dernier_post` ne voient que les posts de la période choisie.
6. **Détection d'emoji approximative.** Des symboles comme ★ ou ✔ sont comptés, alors que ⭐ (U+2B50) et ⏰ (U+23F0) ne le sont pas.
7. **`type_post` peut contenir des valeurs brutes.** Le `default` du `switch` garde le `media_type` tel quel (ex. `share`, `cover_photo`).
8. **`ratio_image` encodé à 0 pour deux cas.** Après encodage `log(l/h)`, une image carrée (1:1) et l'absence d'image donnent toutes deux 0.0.
