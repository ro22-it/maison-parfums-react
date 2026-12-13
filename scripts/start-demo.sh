#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
export DEMO_JWT="$(openssl rand -hex 32)"
demo_compose() { docker compose -f deploy/demo.yaml "$@"; }
(cd frontend && VITE_COLLEGE_DEMO=true VITE_API_URL=http://127.0.0.1:5174 npm run build -- --outDir dist-demo)
demo_compose up -d
for _ in {1..120}; do
  if curl -sf --max-time 5 "http://127.0.0.1:5174/api/v1/perfumes/catalog?size=1" >/dev/null; then
    demo_compose exec -T postgres psql -v ON_ERROR_STOP=1 -U maison_app -d maison_parfums < scripts/demo-catalog.sql
    echo 'Учебный магазин готов http://127.0.0.1:5174/'
    exit 0
  fi
  sleep 1
done
echo 'Учебный API не запустился' >&2
exit 1
