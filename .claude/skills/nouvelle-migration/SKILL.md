---
name: nouvelle-migration
description: créer une migration Flyway dès qu'une table, une colonne ou une contrainte change.
---

1. lister `backend/src/main/resources/db/migration/` et trouver le plus grand numéro N ;
2. créer `V<N+1>__description_en_snake_case.sql`, sans toucher aux fichiers existants ;
3. si des données existantes violeraient une nouvelle contrainte, les corriger dans la même migration, avant la contrainte ;
4. adapter l'entité (`ddl-auto=validate` doit passer) ;
5. ajouter ou adapter les tests `@DataJpaTest` (refus et acceptation) ;
6. lancer `./mvnw -q verify`.