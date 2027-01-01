#!/bin/sh
# Remplace le contenu de la base par celui d'une sauvegarde.
# Usage : restaurer.sh depenses-AAAA-MM-JJ-HHMMSS.dump
set -eu

fichier="/sauvegardes/${1:?nom du fichier de sauvegarde attendu}"

# Une seule transaction : en cas d'échec, la base reste comme avant
pg_restore --clean --if-exists --no-owner --single-transaction --exit-on-error \
    --dbname="$PGDATABASE" "$fichier"

echo "Restauration terminée : $1"