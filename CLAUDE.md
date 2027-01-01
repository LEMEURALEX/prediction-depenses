# Prédiction des dépenses

Application de budget selon la règle 50/30/20 (besoins / envies / épargne).

## Commandes
- Base locale : `docker compose up -d` (identifiants dans `.env`, voir `.env.example`).
- Build + tests : `cd backend && ./mvnw -q verify` (Docker requis : Testcontainers, sortie réduite aux erreurs).
- Avant chaque commit : cd backend && ./mvnw spotless:apply.
- Tests de mutation (à la main, hors CI) : `cd backend && ./mvnw test-compile org.pitest:pitest-maven:mutationCoverage`, rapport dans `backend/target/pit-reports/index.html`.
- Front : `cd frontend && npm run dev` (http://localhost:5173, backend démarré sur 8081).
- Vérification du front : `cd frontend && npm run lint && npm test && npm run build`.
- Application complète : `docker compose --profile complet up -d --build` (http://localhost:8080).

## Stack
Java 25, Spring Boot 4.2, Spring Security (JWT dans un cookie, CSRF), Maven, PostgreSQL 18, Flyway, JUnit 6, AssertJ, Testcontainers, JSpecify + NullAway, React 19, TypeScript, Vite, Vitest.

## Architecture
- Un paquet par fonctionnalité : `utilisateur/`, `mouvement/`, `budget/`, `prediction/`, `demonstration/`, `commun/`.
- Dépendances autorisées : `prediction → budget → mouvement → utilisateur` et `demonstration → mouvement, utilisateur`. Jamais l'inverse.
- `commun/` ne dépend d'aucune fonctionnalité. Les fonctionnalités peuvent dépendre de `commun/`.
- Aucun nom propre à une fonctionnalité (classe, champ, chaîne) dans `commun/`.
- Les dépendances autorisées sont déclarées dans le `package-info.java` de chaque module et vérifiées par `ArchitectureTest`.
- Controller (HTTP uniquement) → Service (métier, `@Transactional`) → Repository.
- Un module n'expose aux autres modules que son service, les types qui figurent dans ses signatures (DTO, records, enums) et ses exceptions métier. `commun/`, sans service, expose ses types partagés. Les autres classes sont placées dans le sous-paquet `internal/` du module.

## Conventions
- DTO en records ; conversion via une méthode statique `from(entité)` dans le DTO.
- Entités : constructeur sans argument `protected`, pas de `@Data`, pas de setters inutiles.
- Injection par constructeur, champs `private final`.
- Null : tout est non nul par défaut, `@Nullable` (JSpecify) signale les exceptions. Chaque paquet, `internal/` compris, a un `package-info.java` en `@NullMarked` ; NullAway le vérifie à la compilation du code principal.
- Argent : `BigDecimal`, arrondi `HALF_EVEN`, jamais `double`.
- Enums JPA : `@Enumerated(EnumType.STRING)`.
- Nommage : verbes en anglais pour les opérations génériques (`create`, `update`, `delete`, `get`, `find`…), français pour tout le reste, code principal et tests compris (`createMouvement`, `Mouvement.update(...)`, `calculerEmpreinte`, `verifierRefus`). Les noms de tests sont des cas en français, sans article.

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
- Avant d'ouvrir une PR :
  1. tout commiter : `git status --short` ne doit rien afficher (un fichier non commité échappe à la relecture) ;
  2. faire relire par le sous-agent `relecteur`, en lui passant le numéro, le titre et la description de l'issue, ainsi que les sorties complètes de `git diff --name-status main...HEAD` et `git diff main...HEAD` ;
  3. afficher le rapport complet (bloquant / à corriger / remarque) dans le chat ou le terminal, sans le résumer ;
  4. corriger tous les points bloquants ; pour chaque point à corriger, le corriger ou justifier pourquoi il ne l'est pas ;
  5. après toute correction, commiter, relancer la relecture et afficher le nouveau rapport ;
  6. attendre l'accord de l'utilisateur, puis ouvrir la PR avec le dernier rapport et les justifications dans sa description.
