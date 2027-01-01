# Prédiction des dépenses
 
[![CI](https://github.com/LEMEURALEX/prediction-depenses/actions/workflows/ci.yml/badge.svg)](https://github.com/LEMEURALEX/prediction-depenses/actions/workflows/ci.yml)
 
Application web de budget personnel selon la règle 50/30/20 (besoins, envies, épargne) : suivi des mouvements, comparaison du réel aux objectifs et prévision du mois suivant.
 
## Stack
 
| Domaine | Technologies |
| :--- | :--- |
| Backend | Java 25, Spring Boot 4.2, Spring Security, Spring Data JPA, Spring Modulith |
| Données | PostgreSQL 18, Flyway |
| Frontend | React 19, TypeScript, Vite, React Router |
| Tests | JUnit, AssertJ, Testcontainers, PIT, Vitest, Testing Library |
| Qualité | NullAway, JSpecify, Spotless, Oxlint, Dependabot |
| Livraison | Docker, GitHub Actions, GHCR, nginx, Caddy |
 
## Architecture
 
```mermaid
flowchart LR
    N[Navigateur] -->|HTTPS| C[Caddy]
    subgraph Serveur
        C --> X[nginx<br/>front React]
        X -->|/api| S[Spring Boot]
        S --> P[(PostgreSQL)]
    end
```
 
Le backend est un monolithe modulaire. Chaque module expose son API à la racine de son paquet, le reste est dans `internal/`. Les dépendances sont vérifiées par Spring Modulith pendant les tests.
 
```mermaid
flowchart TD
    prediction --> budget
    prediction --> mouvement
    budget --> mouvement
    mouvement --> utilisateur
    demonstration --> mouvement
    demonstration --> utilisateur
```
 
`commun` est utilisable par tous les modules et ne dépend d'aucun.
 
| Dossier | Contenu |
| :--- | :--- |
| `backend/` | API Spring Boot |
| `frontend/` | Interface React et configuration nginx |
| `production/` | Compose, Caddy, scripts de sauvegarde et de restauration |
 
## Règles de calcul
 
- **Mouvement** : entrée ou dépense, ponctuelle ou fixe. Un mouvement fixe s'applique chaque mois, de sa date de début à sa date de fin éventuelle.
- **Objectifs** : 50 %, 30 % et 20 % des revenus du mois, arrondis en `HALF_EVEN`. L'épargne absorbe l'écart d'arrondi.
- **Prévision** : mouvements fixes du mois, plus la moyenne des dépenses ponctuelles des trois mois précédents par catégorie. Les revenus ponctuels sont exclus.
 
## API
 
| Méthode | Chemin | Description |
| :--- | :--- | :--- |
| `POST` | `/api/utilisateurs` | Inscription |
| `GET` | `/api/utilisateurs/moi` | Utilisateur connecté |
| `POST` | `/api/utilisateurs/moi/suppression` | Suppression du compte et de ses données |
| `POST` | `/api/connexion`, `/api/deconnexion` | Session |
| `GET`, `POST` | `/api/connexion/demonstration` | Disponibilité et connexion au compte de démonstration |
| `GET`, `POST` | `/api/mouvements` | Liste (filtre `?mois=2026-12`) et création |
| `GET`, `PUT`, `DELETE` | `/api/mouvements/{id}` | Lecture, remplacement et suppression |
| `GET` | `/api/budget/{mois}` | Réel, objectifs et écarts du mois |
| `GET` | `/api/budget/historique?jusqua=2026-12&nombreMois=6` | Budgets de plusieurs mois |
| `GET` | `/api/prediction/{mois}` | Prévision et tendance |
 
Les erreurs suivent le format ProblemDetail (RFC 9457).
 
## Sécurité
 
- JWT d'une heure dans un cookie `HttpOnly`, `SameSite=Strict`, avec protection CSRF.
- Mots de passe hachés avec BCrypt. Blocage de 15 minutes après cinq échecs.
- Données filtrées par utilisateur : la ressource d'un autre utilisateur renvoie 404.
- 10 requêtes par minute et par adresse IP sur la connexion, l'inscription et la suppression du compte.
 
## Lancer l'application
 
Prérequis : Docker.
 
```bash
git clone https://github.com/LEMEURALEX/prediction-depenses.git
cd prediction-depenses
cp .env.example .env
docker compose --profile complet up -d --build
```
 
Avant la dernière commande, renseigner `JWT_SECRET` dans `.env` (32 octets minimum). `DEMONSTRATION_ACTIVE=true` active le compte de démonstration.
 
Application : http://localhost:8080
 
## Développement
 
Prérequis : Java 25, Node 24 et Docker.
 
```bash
docker compose up -d                    # PostgreSQL
cd backend && ./mvnw spring-boot:run    # http://localhost:8081
cd frontend && npm ci && npm run dev    # http://localhost:5173
```
 
```bash
cd backend && ./mvnw verify
cd frontend && npm run lint && npm test && npm run build
```
 
## Intégration et livraison
 
- Chaque pull request : tests, formatage, vérification des modules, contrôle des migrations et construction des images.
- Chaque fusion sur `main` : publication des images sur GHCR, étiquetées avec le commit.
 
## Développement agentique
 
Les fonctionnalités sont développées avec Claude Code : issue, plan validé, implémentation, relecture automatique, pull request, CI, relecture humaine.
 
| Élément | Rôle |
| :--- | :--- |
| [`CLAUDE.md`](CLAUDE.md), [`.claude/rules/`](.claude/rules), [`frontend/CLAUDE.md`](frontend/CLAUDE.md) | Conventions d'architecture, d'API, de tests et d'interface |
| [`relecteur`](.claude/agents/relecteur.md) | Agent en lecture seule, contrôle chaque branche avant la pull request |
| [`traiter-issue`](.claude/skills/traiter-issue/SKILL.md), [`nouvelle-migration`](.claude/skills/nouvelle-migration/SKILL.md) | Procédures |
| [`proteger-migrations.sh`](.claude/hooks/proteger-migrations.sh) | Bloque la modification d'une migration déjà fusionnée |
 