#!/usr/bin/env bash
# Bloque la modification d'une migration Flyway déjà présente sur main.

entree=$(cat)

# Extrait tool_input.file_path du JSON reçu, et remplace les \ de Windows par des /
chemin=$(printf '%s' "$entree" \
  | sed -n 's/.*"file_path"[[:space:]]*:[[:space:]]*"\([^"]*\)".*/\1/p' \
  | sed 's#\\\\#/#g; s#\\#/#g')

# Ne s'intéresse qu'aux migrations
case "$chemin" in
  *backend/src/main/resources/db/migration/V*.sql) ;;
  *) exit 0 ;;
esac

# Chemin relatif à la racine du dépôt, attendu par git
relatif="backend/${chemin#*backend/}"

if git -C "${CLAUDE_PROJECT_DIR:-.}" cat-file -e "main:$relatif" 2>/dev/null; then
  echo "Migration $relatif déjà présente sur main : modification interdite. Crée une nouvelle migration (skill nouvelle-migration)." >&2
  exit 2
fi

exit 0