---
paths:
  - "backend/src/test/**"
---

# Tests (obligatoires pour toute modification)

## Structure et nommage
- Classe qui teste plusieurs opérations : chemin `Classe › Opération › Accepte|Refuse › cas`. Opérations : `Create`, `Read`, `Update`, `Delete`.
- Classe qui teste une seule chose : chemin `Classe › Accepte|Refuse › cas`.
- Le nom de la méthode contient uniquement le cas, sans article : `mouvement_valide`, `id_inconnu`.
- Exemple : `MouvementControllerTest › Create › Accepte › mouvement_valide`.

## Contenu
- Pour chaque contrainte, tester une valeur invalide non nulle, pas seulement `null`.
- Tester les valeurs limites (ex. montant à 0, 255 / 256 caractères).
- Dates fixes, jamais `LocalDate.now()`.

## Types de tests
- Métier : test unitaire sans Spring.
- Controller : `@WebMvcTest` + `@AutoConfigureMockMvc(addFilters = false)` + `@MockitoBean`. Sans `addFilters = false`, la sécurité par défaut de Spring Boot s'appliquerait, pas celle de l'application.
- Sécurité (401, 403, CSRF, cookie) : `@SpringBootTest` avec la vraie chaîne de filtres, jeton CSRF obtenu avec `JetonCsrf.jetonCsrf(mockMvc)`, jamais avec `csrf()` de Spring Security Test (modifie le contexte partagé entre les classes).
- Repository (mapping entité ↔ table) : `@DataJpaTest` + `@Import(TestcontainersConfiguration.class)`, `saveAndFlush` + `clear()` dans la transaction du test.
- Comportement transactionnel d'un service : `@Transactional(propagation = NOT_SUPPORTED)` sur le test, nettoyage en `@AfterEach`, et preuve que le test échoue sans le `@Transactional` du service.
