# Vinany Webapp

Interface Vue 3 + Vite + Pinia + DaisyUI pour la collecte de données Facebook, l'entraînement
de modèles Weka et la simulation de prédiction de l'impact d'une publication.

## Architecture

- `src/views/` : une page par route. Une view assemble des composants, elle ne contient pas de HTML métier.
- `src/entities/` : composants des entités CRUD (Form, List, Table, Card, Details...).
- `src/components/common/` : briques réutilisables (`PageHeader`, `AlertBanner`, `SectionCard`, `StatCard`, `ProgressBar`, `StatusBadge`, `MetricTile`, `EmptyState`).
- `src/components/{collecte,entrainement,simulation}/` : composants des 3 pages métier.
- `src/components/form/`, `button/`, `popup/`... : composants génériques `Genesis*`.
- `src/composables/` : logique et état (une view = un composable).
- `src/lang/french.ts` : tous les textes (i18n). Pas de texte en dur dans les templates.

## Icônes

Font Awesome est chargé en SVG (`library.add` dans `main.ts`), il n'y a pas de CSS `fas`.
Utiliser `<GenesisIcon name="fas fa-heart" />` ou la prop `icon` de `GenesisButton`,
jamais `<i class="fas ...">`.

## Commandes

```sh
npm install
npm run dev          # développement
npm run build        # type-check + build
npm run test:unit    # tests (vitest)
npm run lint
```
