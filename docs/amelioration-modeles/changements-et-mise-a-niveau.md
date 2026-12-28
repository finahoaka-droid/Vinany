# Changements des modèles et mise à niveau

Ce document décrit les changements de la branche `feat/modeles-dynamiques` par rapport à `master` : ce qui a changé, pourquoi, et comment mettre à niveau une installation.

Pour le détail :

- [Calcul des classes et fiabilité des modèles](calcul-des-classes-et-fiabilite.md)
- [Variables de texte et de publicité](variables-texte-et-publicite.md)
- [API d'entraînement et de prédiction](api-entrainement-et-prediction.md)
- [Estimation après publication](estimation-apres-publication.md)

## Vue d'ensemble

| Sujet | Avant | Maintenant |
|---|---|---|
| Classes | Tranches fixes sur tout l'historique, deux ou trois selon la cible | Faible, moyen, élevé par rapport au niveau récent de la page, pour les trois cibles |
| Vues d'avant 2025 | Mélangées aux suivantes, alors que Meta a changé la mesure | Gardées en base, écartées de l'apprentissage |
| Entraînement du modèle retenu | Sur toutes les publications | Sans les trois derniers mois, gardés pour un test final |
| Variables | Format, calendrier, longueur du texte | En plus : niveau de la page, mise en forme, textes proches, publicité |
| Modèles comparés | Un J48 et un Random Forest | Un J48 et trois Random Forest, plus ou moins régularisés |
| Verdict | Fiable, non fiable, insuffisant | En plus : à confirmer |
| Prédiction | Probabilité seule | En plus : confiance élevée ou modérée, avec le taux de réussite passé |
| Après publication | Rien | Estimation à 3 h et 24 h, puis comparaison au résultat réel |
| Vidéo ou album sans vues | Publication ignorée | Publication gardée pour les réactions et les commentaires |

## Classes relatives

Une même valeur n'a pas le même sens selon la période : le niveau de la page change fortement d'un mois à l'autre. Chaque publication est donc comparée à la médiane des 30 dernières publications parues au moins 7 jours plus tôt.

Les bornes viennent des données. Ce sont les tiers des écarts à ce niveau, appris sans les mois réservés. Si une classe est trop petite, le programme passe à deux classes. L'interface affiche les tranches converties au niveau du jour.

Fichiers : `NiveauPage`, `BornesDynamiques`, `ClassesFacebook`.

## Test final et verdict

Les trois derniers mois ne servent ni aux bornes, ni au choix du modèle, ni à son entraînement. Le modèle retenu y est mesuré une seule fois.

Le verdict `FIABLE` demande maintenant que l'avance sur la règle simple dépasse sa marge d'erreur sur ce test. Si l'écart reste dans la marge, le verdict est `A_CONFIRMER`. Cette règle est plus stricte qu'avant : un modèle auparavant fiable peut devenir « à confirmer ».

Fichiers : `PartageTemporel`, `VerdictFiabilite`, `ModelQuality`.

## Nouvelles variables

| Groupe | Colonnes du CSV d'entraînement | Source |
|---|---|---|
| Niveau de la page | `niveau_<mesure>_court`, `_recent`, `_type` | Publications passées |
| Mise en forme | `reel`, `sans_texte`, `nb_emojis`, `nb_sauts_ligne`, `nb_exclamations`, `part_majuscules`, `nb_chiffres` | Texte et lien de la publication |
| Textes proches | `proches_<mesure>`, `proches_similarite` | Dix publications passées au texte le plus ressemblant |
| Publicité | `sponsorisee` | Vues payantes fournies par Meta, ou case cochée dans le brouillon |

Le même code Java calcule ces valeurs à l'entraînement et à la prédiction. Une information inconnue reste absente, elle n'est jamais lue comme 0.

Fichiers : `StyleTexte`, `TextesProches`, `FacebookEncoder`, `WekaEntrainementService`.

## Collecte et base de données

- Table `donnees_facebook_brutes` : colonnes `message`, `reel` et `vues_sponsorisees`.
- Table `donnees_facebook_encoded` : colonnes de mise en forme et `sponsorisee`.
- Un appel de lecture supplémentaire à Meta par publication qui a des vues, pour séparer les vues payantes. La collecte est donc un peu plus longue.
- Modifier une ligne depuis l'interface ne vide plus les champs absents du formulaire, comme l'identifiant Facebook et la date de publication.

Le texte complet des publications est maintenant enregistré en base. Il apparaît aussi dans la fiche et l'export des données brutes.

## Interface et API

- **Prédiction** : le texte saisi est envoyé au serveur. Cases « Vidéo publiée en reel » et « Publication sponsorisée ». L'ancien pourcentage de « confiance » s'appelle désormais « probabilité ».
- **Entraînement** : test final, marge d'erreur et verdict « À confirmer ».
- **Recommandation** : le texte du brouillon met à jour ses mesures. Les suggestions portent aussi sur le format reel et les retours à la ligne.
- **API** : champs facultatifs `message`, `reel` et `sponsorisee` dans la demande. Champs ajoutés dans les réponses : `confiance`, `tauxReussite`, `avertissementNiveau`, `nbTestFinal`, `accuracyTestFinal`, `baselineTestFinal` et `margeTestFinal`. Aucun champ existant n'est retiré.
- **Erreurs** : un texte trop long renvoie une erreur 400 avec un message clair.

## Mise à niveau

1. Sauvegarder la base.
2. Depuis `Vinany/`, exécuter les deux migrations dans cet ordre, en adaptant l'hôte, le port et le nom de la base :

   ```sh
   psql -h localhost -p 5433 -U postgres -d vinany -f sql/migration_2026-12-28_texte_reel_sponsorisee.sql
   psql -h localhost -p 5433 -U postgres -d vinany -f sql/migration_2026-12-28_premieres_heures.sql
   ```

3. Redémarrer l'API et l'interface.
4. Relancer une collecte sur tout l'historique, pour remplir les nouvelles colonnes.
5. Relancer l'entraînement.

Les anciens modèles restent utilisables entre-temps, avec leurs tranches fixes et sans les nouvelles variables.

## Résultats

Mesures du 28 décembre 2026 sur la page VDFI, après la nouvelle collecte complète : 1 693 publications utilisables, dont 1 546 avec des vues. L'exactitude vient de la validation dans le temps.

| Cible | Exactitude | Règle simple | Erreurs graves | Test final, 70 posts | Verdict |
|---|---|---|---|---|---|
| Réactions | 52,6 % | 34,6 % | 13,1 % | 54,3 % contre 54,3 % (± 11,5) | À confirmer |
| Commentaires | 49,5 % | 35,5 % | 15,1 % | 45,7 % contre 31,4 % (± 9,6) | Fiable |
| Vues | 54,7 % | 37,2 % | 14,1 % | 45,7 % contre 58,6 % (± 11,5) | Non fiable |

Une erreur grave confond faible et élevé. Ces chiffres ne se comparent pas à ceux de `master`, dont les classes étaient différentes.

## Limites

- Le verdict « fiable » des commentaires repose sur 70 publications seulement, à confirmer dans le suivi. Les vues font moins bien que la règle simple sur les derniers mois.
- Les mois du test final ont déjà été consultés. Régler les modèles d'après eux fausserait la mesure : juger la suite sur de nouvelles publications.
- Les essais portent sur une seule page.
- Certaines vidéos partagées depuis une autre page restent ignorées, faute de droit de lecture chez Meta.
