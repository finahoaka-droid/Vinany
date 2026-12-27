# Calcul des classes et fiabilité des modèles

Ce document explique comment Vinany range une publication en faible, moyen ou élevé, et comment il juge ses modèles.

## Niveau récent et bornes

Le niveau d'une page change beaucoup d'un mois à l'autre. Les classes comparent donc chaque publication au niveau récent de la page, et non à tout l'historique.

- **Niveau** : médiane des 30 dernières publications parues au moins 7 jours plus tôt (`NiveauPage`). Le même calcul sert à l'entraînement et à la prédiction. Neuf variables `niveau_...` le transmettent aussi aux modèles.
- **Bornes** : tiers des écarts à ce niveau, convertis en valeurs entières (`BornesDynamiques`). Elles bougent à chaque collecte. Si une classe contient moins de 15 % des publications, Vinany passe à deux classes.
- **Vues** : Meta a changé cette mesure fin 2024. Les vues d'avant 2025 restent en base, mais elles sont écartées des bornes et de l'entraînement.
- **Test final** : les trois derniers mois (20 % des publications au plus) ne servent ni au choix du modèle, ni aux bornes, ni à l'entraînement (`PartageTemporel`). En dessous de 20 publications, il n'y a pas de test final. Ajuster les réglages d'après ce test lui ferait perdre sa valeur.
- **Anciens modèles** : ils restent utilisables avec leurs tranches fixes. Relancer l'entraînement pour obtenir les nouvelles bornes.

## Verdict et confiance

Un modèle doit d'abord battre la règle simple dans la validation dans le temps, avec une marge à 95 % et de façon constante. Le test final tranche ensuite :

- `FIABLE` : l'écart avec la règle simple dépasse sa marge d'erreur sur le test final ;
- `A_CONFIRMER` : l'écart reste dans la marge d'erreur, faute d'assez de publications récentes ;
- `NON_FIABLE` : les règles ne sont pas remplies, ou le test final les contredit ;
- `INSUFFISANT` : moins de 60 publications.

Chaque prédiction reçoit aussi une confiance, élevée ou modérée. Elle est élevée quand sa probabilité atteint celle des 30 % de prédictions les plus nettes de la validation. Le taux de réussite observé à ce niveau est affiché. Si les prédictions nettes ne battaient pas la règle simple, aucune confiance n'est donnée.

## Fichiers concernés

Le code se trouve dans `Vinany/src/main/java/org/example/vinany/weka/` : `NiveauPage`, `BornesDynamiques`, `ClassesFacebook`, `PartageTemporel`, `VerdictFiabilite` et `ModelQuality`.
