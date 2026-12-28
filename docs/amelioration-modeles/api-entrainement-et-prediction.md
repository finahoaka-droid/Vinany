# API d'entraînement et de prédiction

Ce document présente les champs ajoutés par l'amélioration des modèles. La référence complète des routes reste [documentation_api.md](../../Vinany/documentation_api.md).

## Demande de prédiction

`POST /simulation/predire` et le champ `brouillon` de `POST /recommandation/suggerer` acceptent trois champs facultatifs.

| Champ | Type | Rôle |
|---|---|---|
| `message` | String | Texte de la publication, 63 206 caractères au plus. S'il est absent, sa mise en forme et sa ressemblance avec d'anciens textes restent inconnues |
| `reel` | boolean | Vidéo publiée en reel. Ignoré pour les autres types |
| `sponsorisee` | boolean | Publicité payante prévue |

Exemple :

```json
{
  "typePost": "video",
  "message": "Nouveau clip ce soir à 19h !",
  "longueurMessage": 28,
  "dureeVideo": 60,
  "reel": true,
  "sponsorisee": false
}
```

Un texte trop long renvoie une erreur 400. Le serveur ne recalcule pas `longueurMessage` : l'envoyer avec le texte.

## Réponse de prédiction

Les champs suivants s'ajoutent à chaque cible (`reactions`, `commentaires`, `vues`).

| Champ | Valeurs | Rôle |
|---|---|---|
| `fiabilite` | `FIABLE`, `A_CONFIRMER`, `NON_FIABLE`, `INSUFFISANT` | Verdict du modèle. `A_CONFIRMER` est nouveau |
| `confiance` | `ELEVEE`, `MODEREE`, `null` | Netteté de cette prédiction par rapport à celles du passé |
| `tauxReussite` | Pourcentage ou `null` | Part des prédictions passées de même confiance qui étaient justes |

`avertissementNiveau`, à la racine de la réponse, signale un niveau de page inconnu ou une collecte trop ancienne. Il existe aussi dans les réponses de recommandation.

## Résultat d'entraînement

`POST /entrainement/lancer` ajoute ces champs à chaque cible. Ils valent `null` s'il n'y a pas assez de publications récentes.

| Champ | Rôle |
|---|---|
| `nbTestFinal` | Nombre de publications des derniers mois utilisées pour le test |
| `accuracyTestFinal` | Exactitude du modèle sur ces publications, de 0 à 100 |
| `baselineTestFinal` | Exactitude de la meilleure règle simple sur les mêmes publications |
| `margeTestFinal` | Marge d'erreur de l'écart entre les deux, en points |
| `erreursGraves` | Part des prédictions qui confondent faible et élevé, de 0 à 100 |

La liste `suivi` décrit les modèles à 3 h et 24 h, voir [Estimation après publication](estimation-apres-publication.md).
