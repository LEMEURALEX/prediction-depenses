---
paths:
  - "backend/src/main/**"
---

# API

## HTTP
- Créer → 201, avec `Location` si la ressource est consultable par une URL ; supprimer → 204 ; ressource inconnue → 404 ; donnée refusée par une contrainte SQL → 409, sans détail technique.

## Exceptions métier
- Étendre `commun/RessourceIntrouvableException` (ex. `MouvementIntrouvableException`).
- Aucune dépendance HTTP dans les services.

## Sécurité
- Tout endpoint est authentifié, sauf ceux listés explicitement comme publics.
- Toute lecture ou écriture de données est filtrée par l'utilisateur connecté, dans le service.
- Ressource d'un autre utilisateur → 404, jamais 403.
- Jamais de mot de passe, de jeton ni d'email dans les logs.

## Validation
- Annotations sur le record `*Request`.
- Une règle portant sur plusieurs champs devient une contrainte de classe dont l'erreur est rattachée au bon champ avec `addPropertyNode` (ex. `CategorieCoherente`).
- Chaque annotation standard (`@NotNull`, `@Size`…) porte un `message` explicite en français ; une contrainte maison le définit par défaut. Jamais de valeur saisie par l'utilisateur dans un message.

## Logs
- Jamais de valeur saisie par l'utilisateur (libellé, montant, dates, données financières) ni de message d'exception SQL : uniquement les noms de champs.
- Erreur inattendue : logger le type et la trace des appels, jamais le message de l'exception ni de ses causes (`ExceptionSansMessage`).
- Les noms de champs et les identifiants techniques sont autorisés.

## Tests
- Toute modification est accompagnée de tests : voir `.claude/rules/tests.md`.
