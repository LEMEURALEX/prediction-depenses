---
paths:
  - "backend/src/main/**"
---

# API

## HTTP
- Créer → 201 + `Location` ; supprimer → 204 ; ressource inconnue → 404.

## Exceptions métier
- Étendre `commun/RessourceIntrouvableException` (ex. `MouvementIntrouvableException`).
- Aucune dépendance HTTP dans les services.

## Validation
- Annotations sur le record `*Request`.
- Une règle portant sur plusieurs champs devient une contrainte de classe dont l'erreur est rattachée au bon champ avec `addPropertyNode` (ex. `CategorieCoherente`).

## Logs
- Jamais de valeur saisie par l'utilisateur (libellé, montant, dates, données financières) ni de message d'exception SQL uniquement les noms de champs.
- Les noms de champs et les identifiants techniques sont autorisés.

## Tests
- Toute modification est accompagnée de tests : voir `.claude/rules/tests.md`.
