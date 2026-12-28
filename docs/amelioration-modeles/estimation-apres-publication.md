# Estimation après publication

La prédiction d'avant publication reste inchangée. Vinany ajoute une estimation à 3 h, puis à 24 h, à partir des premiers commentaires reçus. Elle aide à décider vite : relancer, sponsoriser ou laisser. La page « Suivi » compare ensuite chaque estimation au résultat réel.

## Résultats sur VDFI

Mesures du 28 décembre 2026 avec les modèles de l'application, en validation dans le temps. Le gain compare les deux modèles sur les mêmes publications, avec sa marge d'erreur à 95 %.

| Cible | Règle simple | Avant publication | À 3 h | À 24 h |
|---|---|---|---|---|
| Réactions | 34,6 % | 52,6 % | 55,6 % (+3,0 ± 1,8) | 62,7 % (+10,1 ± 2,9) |
| Commentaires | 35,5 % | 49,5 % | 64,6 % (+15,1 ± 2,9) | 75,1 % (+25,6 ± 3,1) |
| Vues | 37,2 % | 54,7 % | non retenu (+1,4 ± 3,7) | 62,6 % (+7,9 ± 3,8) |

Part d'erreurs graves, quand le modèle confond faible et élevé :

| Cible | Avant publication | À 3 h | À 24 h |
|---|---|---|---|
| Réactions | 13,1 % | 11,6 % | 5,0 % |
| Commentaires | 15,1 % | 6,5 % | 2,1 % |
| Vues | 14,1 % | non retenu | 6,2 % |

Test final sur les 70 publications des trois derniers mois :

| Cible | Règle simple | Avant publication | À 3 h | À 24 h |
|---|---|---|---|---|
| Réactions | 54,3 % | 54,3 % | 55,7 % | 61,4 % |
| Commentaires | 31,4 % | 45,7 % | 64,3 % | 84,3 % |
| Vues | 58,6 % | 45,7 % | non retenu | 51,4 % |

Lecture :

- Une partie du gain sur les commentaires est mécanique, car les premiers comptent dans le total.
- Les réactions restent « à confirmer » : à 24 h, l'avance sur la règle simple ne dépasse pas encore la marge du test final.
- Les vues à 24 h progressent dans le temps, mais restent sous la règle simple sur les trois derniers mois. Les prendre comme une indication.

## Mesures utilisées

Le modèle reçoit deux valeurs de plus, connues à l'âge étudié :

- `premiers_commentaires_3h` ou `_24h` : commentaires reçus, réponses incluses ;
- `premiers_ecart_3h` ou `_24h` : écart à l'habitude de la page au même âge, calculée sur les 30 dernières publications parues au moins 7 jours plus tôt.

Le modèle à 3 h ne voit jamais les mesures à 24 h. Classes, bornes et mois réservés sont ceux des modèles d'avant publication.

Meta donne la date des commentaires, donc l'historique a pu être reconstitué. Ni leur auteur ni leur texte ne sont demandés. Meta ne donne pas la date des réactions ni des vues : elles sont notées au passage pour les nouvelles publications, et pourront servir plus tard, quand une soixantaine de publications auront été relevées.

## Choix des modèles

Un modèle à 3 h ou 24 h est gardé seulement si son gain sur l'estimation d'avant publication dépasse sa marge d'erreur. Sinon rien n'est enregistré pour ce moment, et l'interface le signale. Un modèle retenu lors d'un entraînement précédent n'est plus utilisé si le dernier entraînement ne l'a pas retenu.

La colonne `moment_heures` distingue les modèles : 0 avant publication, 3 ou 24 après. La prédiction et les recommandations lisent uniquement les modèles à 0.

## Relevé automatique

Toutes les 15 minutes, tant que le serveur tourne, l'application lit les publications des 30 derniers jours, en lecture seule. Elle calcule les estimations dont l'heure est passée et les fige en base.

- Serveur éteint : l'estimation est faite au relevé suivant, car les commentaires sont datés. Les réactions et les vues ne sont notées que jusqu'à 30 minutes après 3 h, et 2 heures après 24 h. Au-delà, elles restent inconnues.
- Premier relevé : il remonte tout l'historique collecté, en trois minutes environ pour VDFI.
- Pas de relevé pendant une collecte.
- Pour l'arrêter : `SUIVI_ACTIF=false`. L'intervalle se règle avec `app.suivi.intervalle-ms` dans `application.yml`.

## Bilan des estimations

Une estimation n'est jamais recalculée. Le résultat réel arrive avec une collecte, quand la publication a au moins 7 jours, et il est classé avec les bornes figées au moment de l'estimation.

Le bilan compte seulement les estimations faites dans les 6 jours suivant la publication. Les autres sont affichées avec la mention « Calculée après coup, hors bilan » : leur résultat pouvait déjà être connu du modèle.

## Base de données

Migration : `Vinany/sql/migration_2026-12-28_premieres_heures.sql`, à exécuter après celle du texte et de la publicité. Elle peut être rejouée sans effet.

| Table | Contenu |
|---|---|
| `mesures_publication` | Commentaires, réactions et vues à 3 h et 24 h, une ligne par publication et par âge |
| `publications_suivies` | Publications affichées dans le suivi |
| `estimations_publication` | Classe, probabilité, bornes et modèle de chaque estimation figée |
| `modeles_classification_facebook` | Nouvelle colonne `moment_heures`, à 0 pour les modèles existants |

Après la migration : redémarrer l'API, attendre la fin du premier relevé (ou lancer une collecte sur tout l'historique), puis relancer l'entraînement.

## Routes

| Route | Effet |
|---|---|
| `GET /suivi/publications` | Publications des 30 derniers jours, estimations, résultats réels et bilan. Ne contacte pas Facebook |
| `POST /suivi/releve` | Démarre un relevé en tâche de fond et répond 202 |

`POST /entrainement/lancer` renvoie en plus la liste `suivi`, avec `momentHeures`, `gainPremieresHeures`, `margeGain` et `stocke`. Chaque cible reçoit aussi `erreursGraves`. La liste `cibles` garde ses trois éléments.

## Plafond avant publication

Trois pistes ont été essayées hors application pour améliorer la prédiction d'avant publication. Règle fixée d'avance : intégrer seulement si le gain atteint 3 points et si son intervalle à 95 % exclut 0.

| Piste | Réactions | Commentaires | Vues |
|---|---|---|---|
| Modèle tabulaire pré-entraîné (TabICLv2) | +1,8 [-1,0 ; +4,5] | +0,1 [-2,5 ; +2,8] | -2,6 [-6,2 ; +1,0] |
| Sens du texte (LaBSE, qui couvre le malgache) | +1,0 [-0,6 ; +2,6] | +0,6 [-1,1 ; +2,2] | -0,5 [-2,9 ; +1,9] |
| Contenu de l'image (CLIP) | +0,3 [-1,9 ; +2,5] | +2,2 [-0,4 ; +4,7] | -1,9 [-4,8 ; +0,7] |

Aucune ne remplit la règle : rien n'a été intégré. Essai sur 727 publications (417 pour les vues), antérieures aux trois mois réservés, avec scikit-learn. Textes et images sont restés sur le poste. Pour CLIP, 1 233 publications sur 1 475 avaient une image lisible. Avec ces données, l'exactitude avant publication plafonne autour de 50 à 55 %.

## Limites

- Les essais portent sur une seule page.
- Les mois du test final avaient déjà été consultés pour les modèles d'avant publication. Le bilan de la page « Suivi » est la mesure la plus honnête, sur des publications vraiment nouvelles.
- Un commentaire supprimé avant la reconstitution de l'historique n'est pas compté, alors qu'il l'est dans un relevé fait à temps.
- Les tables de suivi ne distinguent pas encore les pages d'un même compte, sauf par le préfixe de l'identifiant Facebook. À compléter lors de la fusion avec `feat/parcours-utilisateur`.
