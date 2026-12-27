# Variables de texte et de publicité

La collecte enregistre aussi le texte, le format reel et les vues payantes de chaque publication. Les modèles en tirent trois groupes de variables.

## Groupes de variables

- **Mise en forme** (`StyleTexte`) : reel, absence de texte, nombre d'emojis, de retours à la ligne, de points d'exclamation et de chiffres, part de majuscules.
- **Textes proches** (`TextesProches`) : résultat des dix publications passées au texte le plus ressemblant, par rapport au niveau de la page à leur date. La comparaison porte sur des groupes de 3 à 5 lettres. Seules comptent les publications parues au moins 7 jours plus tôt.
- **Publicité** : une publication est sponsorisée si une partie de ses vues vient de la publicité. Dans un brouillon, l'utilisateur l'indique lui-même.

## Colonnes

| Donnée | Table brute | Table encodée | CSV d'entraînement |
|---|---|---|---|
| Texte | `message` | - | - |
| Format reel | `reel` | `reel` | `reel` |
| Publicité | `vues_sponsorisees` | `sponsorisee` | `sponsorisee` |
| Mise en forme | - | `sans_texte`, `nb_emojis`, `nb_sauts_ligne`, `nb_exclamations`, `part_majuscules`, `nb_chiffres` | Mêmes noms |
| Textes proches | - | - | `proches_reactions`, `proches_commentaires`, `proches_vues`, `proches_similarite` |

Les textes proches ne sont pas enregistrés en base : ils sont recalculés à chaque entraînement et à chaque prédiction, avec le même code.

## Informations inconnues

Une information non collectée reste inconnue, jamais lue comme 0. Après la migration, relancer une collecte sur tout l'historique, puis l'entraînement. Les anciens modèles restent utilisables sans ces variables.

Les textes proches demandent au moins 20 publications passées dont la mesure est connue. En dessous, ils restent inconnus.
