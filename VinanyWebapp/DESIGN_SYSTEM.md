# Design system Vinany

> Page de référence dans l'application : **/design-system** (http://localhost:5173/design-system).
> Elle reproduit la planche avec les vrais composants : tout écart sur le site doit être corrigé
> pour ressembler à cette page.

Ce fichier reprend la planche « Design Systems ». Tout est appliqué dans
`src/assets/styles/main.css` (Tailwind CSS v4 + daisyUI v5).

## Couleurs

La palette par défaut de Tailwind est **désactivée** (`--color-*: initial`), ainsi que les thèmes
intégrés de daisyUI. Une classe comme `text-gray-500` ou `bg-blue-600` ne produit plus rien : seules
les couleurs de la planche existent.

| Couleur  | Base      | 80 %      | 60 %      | 40 %      | 20 %      |
| -------- | --------- | --------- | --------- | --------- | --------- |
| `navy`   | `#06062D` | `#383857` | `#6A6A81` | `#9B9BAB` | `#CDCDD5` |
| `violet` | `#411AFF` | `#6748FF` | `#8D76FF` | `#B3A3FF` | `#D9D1FF` |
| `green`  | `#2FDE97` | `#59E5AC` | `#82EBC0` | `#ACF2D5` | `#D5F8EA` |
| `alert`  | `#FF1D1D` | `#FF4A4A` | `#FF7777` | `#FFA5A5` | `#FFD2D2` |
| `warn`   | `#FFC21D` | `#FFCE4A` | `#FFDA77` | `#FFE7A5` | `#FFF3D2` |
| `mint`   | `#EBFFF7` |           |           |           |           |

Les teintes sont la couleur mélangée au blanc (80 / 60 / 40 / 20 %) : elles correspondent aux
4 carrés de la planche. Classes : `bg-violet-40`, `text-navy-60`, etc.

Dégradés : `bg-gradient-mint` (vert → menthe), `bg-gradient-aurora` (violet → menthe),
`bg-gradient-forest` (vert → navy), `bg-gradient-night` (violet → navy).

Thèmes : `vinany-light` (par défaut) et `vinany-dark`, rien d'autre.

## Typographie — Mozilla Text

| Style        | Graisse  | Taille | Classe            | Balise par défaut |
| ------------ | -------- | ------ | ----------------- | ----------------- |
| Header 1     | Bold     | 64px*  | `text-h1`         | `h1`              |
| Header 2     | Bold     | 32px   | `text-h2`         | `h2`              |
| Header 3     | Bold     | 24px   | `text-h3`         | `h3`              |
| Header 4     | SemiBold | 18px   | `text-h4`         | `h4`, `.card-title` |
| Header 5     | SemiBold | 16px   | `text-h5`         | `h5`, `h6`        |
| Body Large   | Medium   | 18px   | `text-body-lg`    |                   |
| Main Text    | Regular  | 16px   | `text-body`       | `body`            |
| Small Text   | Regular  | 12px   | `text-small`      | `small`           |
| Pre Title    | Bold     | 10px, capitales | `pretitle` |                   |
| Button Text  | Bold     | 14px   | `text-button`     | `.btn`            |
| Link         | Bold     | 12px, capitales | `link-ds`  |                   |

\* Header 1 descend à 40px sur mobile et atteint 64px à partir de 1024px de large.

Les classes Tailwind existantes sont ramenées sur ces tailles : `text-xs` = 12, `text-sm` = 14,
`text-base` = 16, `text-lg` / `text-xl` = 18, `text-2xl` = 24, `text-3xl` / `text-4xl` = 32,
`text-5xl` et plus = 64. Les graisses sont limitées à 400, 500, 600 et 700.

## Espaces

4 · 8 · 12 · 16 · 20 · 24 · 32 · 40 · 48 · 64 · 80 · 96 · 128 · 256 px (unité Tailwind de 4px :
`p-1` = 4, `p-3` = 12, `p-6` = 24, `p-8` = 32, `p-16` = 64…). Les valeurs hors planche (2, 6, 10,
14, 56px) ont été remplacées par la valeur de la planche la plus proche.

## Rayons

4 · 10 · 16 · 20 · 24 px : `rounded-sm` = 4, `rounded-md` = 10, `rounded-lg` = 16,
`rounded-xl` = 20, `rounded-2xl` / `rounded-3xl` = 24.

## Icônes — Phosphor (Regular / Bold)

Le composant `src/components/icons/PhosphorIcon.vue` est enregistré sous le nom
`<font-awesome-icon>` : toutes les icônes existantes (« fas fa-gear », « fa-solid fa-trash »…)
s'affichent avec l'icône Phosphor équivalente. Pour une icône Bold : `weight="bold"`.

## Boutons

| Taille | Hauteur | Texte | Marges | Pan coupé | Classe       |
| ------ | ------- | ----- | ------ | --------- | ------------ |
| Small  | 32px    | 12px  | 16px   | 8px       | `btn btn-sm` |
| Medium | 40px    | 14px  | 24px   | 10px      | `btn`        |
| Large  | 48px    | 18px  | 32px   | 12px      | `btn btn-lg` |

Forme : coins coupés en haut à droite et en bas à gauche. Avec icône : ajouter
`<font-awesome-icon icon="arrow-up-right" />` après le texte.

| État     | Solid (`btn-primary`)        | Outline (`btn-outline`)                     |
| -------- | ---------------------------- | ------------------------------------------- |
| Default  | fond violet, texte blanc     | fond blanc, contour violet 40, texte violet |
| Hover    | fond violet 60               | contour violet 20, texte violet 60          |
| Pressed  | fond violet 80               | fond violet 20, contour violet 40           |
| Disabled | fond violet 20, texte blanc  | contour et texte violet 20                  |

Toutes les couleurs pleines (`btn-secondary`, `btn-accent`, `btn-neutral`, `btn-info`,
`btn-success`) prennent le style Solid. Un `.btn` sans couleur prend le style Outline.
`btn-error` garde la couleur alerte (actions de suppression). Pas de taille XS dans la planche :
`btn-xs` est ramené sur Small.

## Composants

- `.card` : rayon 16px, coin coupé en haut à droite (comme les cartes couleur de la planche).
- `FeatureCard.vue` : carte « fonctionnalité » (survol : fond violet, liste dépliée).
- Tableaux : ligne d'entête vert 40, en Pre Title.
- Champs : rayon 10px, focus violet.
