#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
umask 077
mkdir -p backups
file="backups/maison-$(date -u +%Y%m%dT%H%M%SZ)-$$.dump"
docker compose exec -T postgres pg_dump -U maison_app -d maison_parfums -Fc > "$file.part"
docker compose exec -T postgres pg_restore --list < "$file.part" >/dev/null
mv "$file.part" "$file"
printf '%s\n' "$file"
