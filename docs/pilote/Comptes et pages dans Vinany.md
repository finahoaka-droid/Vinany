Dans la version pilote de Vinany, chacun crée son compte et se connecte avant d’utiliser l’application. Un identifiant de page Facebook et un jeton suffisent pour lancer une première collecte. L’utilisateur peut ensuite enregistrer ses pages pour ne plus ressaisir ces informations.

Le périmètre général est validé. La [conception technique](Conception%20technique%20de%20Vinany.md) détaille les huit volets, les diagrammes et les critères de recette. Les phases 0 à 4 sont réalisées : reprise des données de VDFI, comptes, pages et jetons, collecte et données séparées par page, puis [choix des versions de modèles](Conception%20technique%20de%20Vinany.md#bilan-de-la-phase-4). La connexion Facebook reste à développer. Le pilote fonctionne en local, sans déploiement prévu pour l’instant.

# Parcours d’accès

**Page d’accueil publique.** Un visiteur sans session voit une page de présentation avec « Créer un compte » et « Se connecter ». Il n’accède à aucune donnée, prédiction ou page de démonstration.

**Démarrage rapide.** Après connexion, l’utilisateur saisit l’identifiant d’une page, son jeton et une période, puis lance la collecte. Vinany vérifie le jeton auprès de Meta et crée automatiquement une page non enregistrée dans le compte. L’entraînement, la prédiction et les recommandations fonctionnent sur cette page sans autre configuration.

**Pages enregistrées.** Dans « Mes pages », l’utilisateur enregistre les pages qu’il utilise régulièrement. Vinany conserve alors leur jeton chiffré, affiche son état et permet de le renouveler. Une page non enregistrée peut être enregistrée à tout moment sans perdre ses publications ni ses modèles.

| | Page non enregistrée | Page enregistrée |
| - | - | - |
| Création | Automatique à la première collecte | Choix explicite dans « Mes pages » ou option cochée au lancement |
| Jeton | Demandé à chaque collecte, jamais écrit en base | Chiffré en base et réutilisé |
| Publications et modèles | Conservés dans le compte | Conservés dans le compte |
| Diagnostic et renouvellement | Vérification au lancement | Fiche de page, rappel d’échéance, renouvellement |

Un clic sur le nom de la page ouvre la liste des pages du compte, enregistrées ou non. Le choix s’applique à l’onglet. À la connexion, Vinany ouvre la dernière page utilisée. L’utilisateur retrouve les données et les modèles de la page choisie sans nouvelle saisie.

# Périmètre retenu

- Inscription libre. Chaque utilisateur crée lui-même son compte Vinany, puis se connecte avec son identifiant et son mot de passe.

- Mot de passe modifiable par l’utilisateur. En cas d’oubli, le responsable du pilote le réinitialise, car l’inscription ne demande pas d’e-mail.

- Démarrage rapide avec un identifiant de page et un jeton, sans enregistrement préalable.

- Enregistrement d’une page de deux façons depuis « Mes pages ». L’utilisateur saisit l’identifiant et le jeton, ou autorise Vinany via Facebook et sélectionne les pages à rattacher. Dans le second cas, Vinany récupère le nom, l’identifiant et le jeton.

- Gestion indépendante des pages. Deux utilisateurs peuvent rattacher la même page Facebook à leur compte. Chacun dispose de son propre jeton, de ses collectes et de ses modèles.

- Une seule application Meta commune à Vinany pour la connexion Facebook. La connexion au compte Vinany reste indépendante de Facebook.

- Stockage chiffré du jeton d’accès de chaque page enregistrée.

- Fiche de diagnostic du jeton et possibilité de le mettre à jour.

- Sélecteur global par onglet. La page choisie dans la barre de navigation reste active pendant la navigation. Deux onglets peuvent utiliser des pages différentes.

- Pour chaque prédiction, l’utilisateur choisit séparément les modèles de réactions, de commentaires et de vues. Chaque cible utilise par défaut le dernier modèle entraîné pour ce compte et cette page. Le résultat indique les versions utilisées.

- Suppression d’une page ou du compte par l’utilisateur, avec une page publique expliquant comment demander l’effacement des données.

- Colonnes visibles réglées par compte. Le choix d’un utilisateur ne modifie pas l’affichage des autres.

- Passage de l’API Graph de Meta à la version v27.0. La v21.0 s’arrête le [21 janvier 2027](https://developers.facebook.com/documentation/development/graph-api/changelog).

- Respect des [conventions de code du projet](../../AGENTS.md#conventions-de-code) pour tous les ajouts, avec la documentation Swagger et les annotations déjà utilisées.

- À la fin de l’implémentation, fournir un nouveau guide Google Docs illustré du parcours complet, distinct du tutoriel historique. Le faire tester sur la version livrée.

# Continuité des données

**État constaté le 27 décembre 2026.** La collecte et l’entraînement attendus sont terminés. La base contient 1 545 publications brutes et autant de lignes encodées, toutes issues de la page VDFI, avec le même ensemble de `fb_post_id`. Elle contient aussi trois modèles entraînés sur ces 1 545 lignes.

**Conservation intégrale des données vérifiées.** Conserver les publications brutes et encodées, les versions des modèles et leurs rapports lorsque leur provenance est établie. Le verdict `NON_FIABLE` ne justifie pas de supprimer un modèle. Seule une suppression demandée par l’utilisateur efface ses données.

**Anciennes traces mises de côté.** Les 13 fichiers `trace_collecte` de 102 à 124 publications semblent provenir d’une autre page. Ils ne contiennent ni identifiant de page ni `fb_post_id`. Ils ne sont ni importés, ni rattachés à VDFI, ni utilisés pour l’entraînement, pas plus que les fichiers `trace_encoded` correspondants.

**Point de contrôle.** Le schéma actuel ne relie pas chaque modèle à une page. Relever l’état de la base juste avant la migration, car de nouvelles collectes peuvent encore intervenir.

**Contrôles proposés.** Sauvegarder l’existant et désigner le compte destinataire. Vérifier son accès à la page auprès de Meta. Comparer avant et après migration les identifiants des publications, les volumes bruts et encodés, les versions et les résultats par cible. Justifier chaque écart par un élément conservé à part.

# Isolation des données

Depuis la phase 3, les publications, les modèles, la progression, les rapports et les fichiers sont propres à chaque page d’un compte. Le réglage des colonnes est propre au compte.

**Pages non enregistrées (décision validée).** Chaque identifiant Facebook différent crée sa propre entrée non enregistrée. Saisir une autre page ne mélange donc jamais les publications ni les modèles. Une nouvelle collecte sur une page déjà connue du compte réutilise la même page et son historique. Une page non enregistrée reste disponible jusqu’à sa suppression par l’utilisateur, sans purge automatique.

**Opérations en cours.** Chaque collecte et chaque entraînement restent associés au compte et à la page choisis au lancement, même si l’utilisateur change de page entre-temps. La progression et le résultat restent consultables sur la page d’origine.

**Critère de vérification.** Si Alice et Bruno ajoutent la même page et que seule Alice lance une collecte et un entraînement, Bruno ne voit aucune de ses données et ne peut pas utiliser ses modèles. Le remplacement du jeton de Bruno laisse celui d’Alice intact.

**Page active.** Le choix de l’onglet s’applique aux listes, aux exports, à la collecte, à l’entraînement, à la prédiction et aux recommandations. Le nom de la page reste visible avant chaque lancement. Si la page B n’a pas de modèle, Vinany propose un entraînement sans utiliser les modèles ou le CSV de la page A.

# Gestion des jetons

**Saisie manuelle.** Vinany vérifie auprès de Meta que le jeton appartient à la page indiquée. Un jeton de courte durée [expire en quelques heures](https://developers.facebook.com/docs/facebook-login/guides/access-tokens/get-long-lived/) et peut s’arrêter pendant une longue collecte. Pour une page enregistrée, recommander un jeton de longue durée.

**Ajout via Facebook.** Après autorisation, Vinany présente les [pages accessibles](https://developers.facebook.com/docs/pages-api/getting-started/). Pour chaque page sélectionnée, le serveur obtient le jeton longue durée, vérifie l’identité de la page et les permissions, puis chiffre le jeton avant de l’enregistrer.

**Fiche de page.** Afficher la validité, la page, l’application émettrice, les permissions, les dates disponibles et le dernier contrôle. Le [diagnostic de Meta](https://developers.facebook.com/docs/graph-api/reference/debug_token/) exige une autorisation liée à l’application qui a délivré le jeton. Un jeton saisi à la main et créé avec une autre application donne donc un diagnostic partiel. Distinguer un diagnostic indisponible d’un jeton invalide.

**Renouvellement.** Un [jeton de page longue durée](https://developers.facebook.com/docs/facebook-login/guides/access-tokens/get-long-lived/) peut être invalidé même sans échéance fixe. L’utilisateur colle un nouveau jeton ou réautorise la même page via Facebook. Si la vérification échoue, le serveur conserve la configuration précédente et l’historique.

# Accès au pilote

**Inscription libre.** Tout inscrit peut se connecter à Vinany et utiliser le démarrage rapide avec un jeton valide pour sa page.

**Connexion Facebook.** Elle est prévue en phase 5, après la saisie manuelle. L’adresse de retour en `localhost` est à tester avant son développement. Pour ajouter une page par ce moyen, il faut un rôle dans l’application Meta commune et les droits nécessaires sur la page. Avec un [accès standard](https://developers.facebook.com/docs/graph-api/overview/access-levels/), Meta réserve les permissions aux personnes ayant un rôle dans l’application.

**Parcours en cas de refus.** L’utilisateur reste connecté à Vinany. « Mes pages » explique les conditions du pilote, permet de réessayer et propose la saisie manuelle. Si Meta ne précise pas la cause du refus, Vinany ne déduit pas qu’un rôle manque. Aucune page ni aucun jeton ne sont enregistrés en cas d’échec.

**Fonctionnement local.** L’interface et l’API tournent sur le même poste. L’hébergement, le nom de domaine et le HTTPS sont hors périmètre.

# Suppression des données

**Oublier un jeton.** La page redevient non enregistrée. Ses publications et ses modèles restent disponibles, et la prochaine collecte demande un nouveau jeton.

**Supprimer une page.** Vinany efface le jeton, les publications, les modèles, les rapports et les fichiers de cette page pour ce compte. Les autres comptes liés à la même page Facebook ne sont pas touchés.

**Supprimer le compte.** Vinany efface toutes les pages du compte, ses préférences et son identifiant. L’opération demande le mot de passe.

Ces suppressions sont définitives et demandent une confirmation. Meta exige que chaque application explique [comment demander l’effacement](https://developers.facebook.com/docs/development/create-an-app/app-dashboard/data-deletion-callback) des données. Une page accessible sans compte décrit ces trois actions et le contact du responsable du pilote.

# Architecture proposée

Les diagrammes et les contrats se trouvent dans la [conception technique](Conception%20technique%20de%20Vinany.md).

**Lien entre compte et page.** Chaque page, enregistrée ou non, possède un identifiant interne propre au compte. Vue mémorise cet identifiant dans l’onglet. Spring vérifie à chaque requête que la page appartient au compte connecté. Le jeton enregistré reste côté serveur.

**Exemple de collecte.** Alice saisit l’identifiant et le jeton de la page A. Le serveur vérifie le jeton, crée la page non enregistrée et lance une collecte liée à cette page. Les lignes brutes et encodées sont associées par page interne et par `fb_post_id`. Les fichiers, les rapports et les modèles restent séparés même si Bruno collecte les mêmes publications.

**Contrôles du pilote.** Vérifier avec deux comptes, deux pages et deux onglets que chacun retrouve ses propres résultats. Tester une page non enregistrée, son enregistrement, un compte sans autorisation Meta, un jeton invalidé et une page sans données. Vérifier que l’API refuse l’accès sans session et l’accès aux données d’un autre compte, y compris pour les exports.

**Ouverture publique ultérieure.** Avant d’ouvrir la connexion Facebook au public, obtenir l’accès avancé auprès de Meta et valider le parcours avec une personne sans rôle dans l’application.

# Analyse ultérieure

Examiner les résultats par cible avec Nomena. L’entraînement du 27 décembre 2026 classe les réactions `FIABLE` (64,0 % contre 56,2 % pour la référence simple). Les commentaires (58,7 % contre 63,7 %) et les vues (49,6 % contre 53,1 %) sont `NON_FIABLE`. Comparer aussi ces valeurs aux références du rapport Weka avant de choisir les améliorations.

Le document [changements_dataset.md](../../changements_dataset.md) porte sur un ancien jeu de 110 publications. Ses constats sont à revérifier sur les données de VDFI. Sa consigne de vider les tables ne s’applique pas au pilote, qui conserve l’historique.
