#!/bin/sh
# Copie les packs de la dernière release GitHub à côté du site (GitHub n'envoie pas d'en-tête CORS : le navigateur ne
# peut pas les y lire directement). À lancer par cron, après la publication du jeudi matin.
# Usage : fetch-packs.sh /chemin/du/site
set -eu
site=${1:?chemin du site attendu}
base=https://github.com/anishda/cartel/releases/latest/download
tmp=$(mktemp -d "$site/.packs.XXXXXX")
trap 'rm -rf "$tmp"' EXIT

curl -fsSL --retry 3 -o "$tmp/manifest.json" "$base/manifest.json"
for file in $(grep -o '"file": *"[a-z0-9-]*\.pack\.db"' "$tmp/manifest.json" | cut -d'"' -f4); do
    curl -fsSL --retry 3 -o "$tmp/$file" "$base/$file"
done

# Le manifeste en dernier : il ne doit jamais annoncer un pack qui n'est pas encore là.
mkdir -p "$site/packs"
chmod 644 "$tmp"/*
mv "$tmp"/*.pack.db "$site/packs/"
mv "$tmp/manifest.json" "$site/packs/"
