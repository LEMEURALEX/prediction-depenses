---
paths:
  - "backend/src/test/**"
---

# Tests (obligatoires pour toute modification)
- Métier : test unitaire sans Spring.
- Organiser les tests avec `@Nested` par comportement `Accepte`/`Refuse`, sur le modèle de `MouvementRepositoryTest`.
- Pour chaque contrainte, tester une valeur invalide non nulle, pas seulement `null`.
- Controller : `@WebMvcTest` + `@MockitoBean`.
- Repository : `@DataJpaTest` + `@Import(TestcontainersConfiguration.class)`.
- Dates fixes dans les tests, jamais `LocalDate.now()`.
