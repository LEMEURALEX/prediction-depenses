# Prédiction des dépenses

Application de budget selon la règle 50/30/20 (besoins / envies / épargne).

## Commandes
- Base locale : `docker compose up -d` (identifiants dans `.env`, voir `.env.example`).
- Build + tests : `cd backend && ./mvnw -q verify` (Docker requis : Testcontainers, sortie réduite aux erreurs).

## Stack
Java 25, Spring Boot 4.2, Maven, PostgreSQL 18, Flyway, JUnit 5, AssertJ, Testcontainers.

## Architecture
- Un paquet par fonctionnalité : `mouvement/`, `budget/`, `prediction/`, `commun/`.
- Dépendances autorisées : `prediction → budget → mouvement`. Jamais l'inverse.
- `commun/` ne dépend d'aucune fonctionnalité. Les fonctionnalités peuvent dépendre de `commun/`.
- Aucun nom propre à une fonctionnalité (classe, champ, chaîne) dans `commun/`.
- Les dépendances autorisées sont déclarées dans le `package-info.java` de chaque module et vérifiées par `ArchitectureTest`.
- Controller (HTTP uniquement) → Service (métier, `@Transactional`) → Repository.

## Conventions
- DTO en records ; conversion via une méthode statique `from(entité)` dans le DTO.
- Entités : constructeur sans argument `protected`, pas de `@Data`, pas de setters inutiles.
- Injection par constructeur, champs `private final`.
- Argent : `BigDecimal`, arrondi `HALF_EVEN`, jamais `double`.
- Enums JPA : `@Enumerated(EnumType.STRING)`.
- Nommage : verbes en anglais, vocabulaire métier en français (`createMouvement`, `updateMouvement`, `Mouvement.update(...)`). Les noms de tests sont des cas en français, sans article.

## Base de données
- Schéma géré uniquement par Flyway (`ddl-auto=validate`).
- Ne JAMAIS modifier une migration existante : créer `V<n+1>__description.sql`.
- Les règles métier critiques sont aussi garanties par des contraintes SQL.

## Règles de travail
- Une branche par tâche, jamais de commit sur `main`.
- Petits commits, un seul sujet par commit, messages en français.
- La CI doit être verte avant toute demande de revue.
- Ne pas ajouter de dépendance sans le signaler explicitement dans la PR.
- Nommage des branches : `feature/nom-branche` pour les issue ajoutant une fonctionnalité, `bugfix/nom-branche` pour les issues corrigeant un bug ou une erreur, `chore/nom-branche` pour la mise à jour de la documentation, configuration ou monté de version.
- Avant d'ouvrir une PR : faire relire par le sous-agent `relecteur`, en lui passant la
  sortie de `git diff --name-only main`, traiter les points bloquants, et copier son rapport
  dans la description de la PR.