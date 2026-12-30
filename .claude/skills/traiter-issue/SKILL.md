---
name: traiter-issue
description: Préparer le plan d'implémentation d'une issue GitHub du projet. À utiliser quand l'utilisateur demande de traiter une issue par son numéro.
---

1. Lire l'issue et tous ses commentaires : `gh issue view <N> --comments`. Si `gh` est absent ou non connecté, s'arrêter et le signaler : ne pas deviner le contenu del'issue.
2. Vérifier que `main` local est à jour (`git fetch`), et partir de `origin/main`.
3. Choisir le préfixe de branche selon CLAUDE.md (`feature/`, `bugfix/`, `chore/`).
4. Proposer un plan : fichiers modifiés, tests prévus (un par critère d'acceptation), découpage en commits.
5. Signaler explicitement :
   - tout écart entre le plan et l'issue, avec sa raison ;
   - toute décision non tranchée par l'issue, sous forme de question.
6. Ne rien modifier avant la validation du plan.