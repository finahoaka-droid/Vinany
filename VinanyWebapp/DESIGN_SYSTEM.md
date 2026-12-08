# Design system Vinany

Inspiré du site e-Fanamby et du design system fourni. Tout est défini dans
`src/assets/styles/main.css` (Tailwind CSS v4 + daisyUI v5). Il n'y a plus de `tailwind.config.js` :
avec Tailwind v4, la configuration se fait dans le CSS (`@theme`).

## Couleurs (classes Tailwind)

| Token        | Hex       | Usage                                    |
| ------------ | --------- | ---------------------------------------- |
| `navy`       | `#06062D` | Barre de navigation, héros, texte        |
| `violet`     | `#411AFF` | Couleur primaire (`btn-primary`, liens)  |
| `green`      | `#2FDE97` | Appels à l'action (`btn-accent`)         |
| `mint`       | `#EBFFF7` | Fond des pages (`bg-base-200`)           |
| `violet-25`  | `#D9D1FF` | Fonds doux                               |
| `green-200`  | `#ADF2D6` | Ligne d'entête des tableaux              |
| `alert`      | `#FF1D1D` | Erreurs                                  |
| `warn`       | `#FFC21D` | Avertissements                           |

Thèmes daisyUI : `vinany-light` (par défaut) et `vinany-dark`. Les anciens thèmes sont dans
`themes-legacy.css` et restent disponibles dans les paramètres.

## Typographie

Mozilla Text (400, 500, 600, 700) via `@fontsource/mozilla-text`.

## Utilitaires maison

| Classe               | Effet                                                        |
| -------------------- | ------------------------------------------------------------ |
| `cut-br`             | Coin coupé en bas à droite (`[--cut:12px]` pour la taille)  |
| `cut-tr`             | Coin coupé en haut à droite                                  |
| `cut-tr-bl`          | Coins coupés en haut à droite et en bas à gauche            |
| `bracket`            | Petit crochet « Γ » décoratif en haut à gauche              |
| `bg-hero`            | Navy avec halo violet (héro e-Fanamby)                       |
| `bg-glow`            | Halo violet centré (maquette Vinany)                         |
| `bg-gradient-mint` / `-aurora` / `-forest` / `-night` | Les 4 dégradés du design system |
| `text-gradient-green`| Texte en dégradé vert                                        |
| `glass-dark`         | Carte en verre dépoli sur fond sombre                        |
| `eyebrow`            | Sur-titre : petit, gras, en majuscules                       |
| `arrow-chip`         | Carré blanc avec flèche, à placer dans un bouton            |

Automatique : tous les `.btn` (sauf ghost, link, circle, square, xs) ont le coin coupé en bas à
droite, et toutes les `.card` ont le coin coupé en haut à droite. Pour désactiver ce coin sur une
carte, ajoutez la classe `no-notch`.
