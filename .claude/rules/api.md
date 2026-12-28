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
- Jamais de valeur saisie par l'utilisateur (données financières), uniquement les noms de champs.

## Tests
- Toute modification est accompagnée de tests : voir `.claude/rules/tests.md`.
