#!/bin/sh
# Sauvegarde la base dans /sauvegardes et garde les 7 dernières.
set -eu
# Fichiers lisibles par leur propriétaire seulement : ils contiennent toutes les données
umask 077

CONSERVEES=7
fichier="/sauvegardes/depenses-$(date -u +%Y-%m-%d-%H%M%S).dump"
partiel="$fichier.partiel"
trap 'rm -f "$partiel"' EXIT

pg_dump --format=custom --no-owner --file="$partiel"
# Refuse un fichier illisible, puis lui donne son nom définitif
pg_restore --list "$partiel" > /dev/null
mv "$partiel" "$fichier"

# Par nombre et non par âge : si les sauvegardes s'arrêtent, les anciennes restent
ls -1 /sauvegardes/depenses-*.dump | sort -r | tail -n +$((CONSERVEES + 1)) | while read -r ancienne; do
    rm -- "$ancienne"
done

echo "Sauvegarde terminée : $(basename "$fichier")"