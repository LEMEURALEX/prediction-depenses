# Front

## Organisation
- Un dossier par fonctionnalité, comme le backend : `utilisateur/`, `mouvement/`, `budget/`, `prediction/`, `commun/`.
- `commun/` ne dépend d'aucune fonctionnalité.
- Composants en fonctions, un par fichier, nommés en français (`PageConnexion.tsx`).

## API
- Tous les appels passent par `commun/api.ts`, jamais de `fetch` dans un composant.
- Types TypeScript identiques aux records Java. Pas de `any`.
- Les erreurs suivent le format ProblemDetail ; `erreurs` est affiché champ par champ.
- Le backend valide : ne pas recopier ses règles dans le front.

## Style
- Classes et variables de `commun/theme.css`. Aucune couleur écrite en dur ailleurs.
- Style propre à un composant : CSS Module à côté du composant.
- Conçu d'abord pour mobile (375 px), puis adapté à l'ordinateur à partir de 1024 px. Toute nouvelle page est vérifiée à 375, 768, 1024 et 1440 px.
- Montants : `Intl.NumberFormat('fr-FR')` et classe `montant`.
- Textes en français, vouvoiement.

## Accessibilité
- Chaque champ a un `label` ; son erreur est reliée par `aria-describedby` et `aria-invalid`.
- Une couleur ne porte jamais seule une information.

## Tests
- Vitest et Testing Library, à côté du fichier testé.
- Chercher les éléments par rôle ou par label, pas par classe CSS.
- Vérification : `npm run lint && npm test && npm run build`.