#!/usr/bin/env bash
set -euo pipefail

suffix="$(date +%s)-$$"
test_network="maison-clean-$suffix"
test_db="maison-clean-db-$suffix"
test_api="maison-clean-api-$suffix"

cleanup() {
  docker rm -f "$test_api" "$test_db" >/dev/null 2>&1 || true
  docker network rm "$test_network" >/dev/null 2>&1 || true
}
trap cleanup EXIT

docker network create "$test_network" >/dev/null
docker run -d --name "$test_db" --network "$test_network" \
  -e POSTGRES_DB=maison_parfums \
  -e POSTGRES_USER=maison_app \
  -e POSTGRES_PASSWORD=clean-test-password \
  postgres:16-alpine >/dev/null

ready=0
for _ in {1..30}; do
  if docker exec "$test_db" pg_isready -U maison_app -d maison_parfums >/dev/null 2>&1; then
    ready=1
    break
  fi
  sleep 1
done
if [[ "$ready" != 1 ]]; then
  docker logs "$test_db" >&2
  exit 1
fi

docker run -d --name "$test_api" --network "$test_network" -p 127.0.0.1::8080 \
  -e "DB_URL=jdbc:postgresql://$test_db:5432/maison_parfums" \
  -e JAVA_TOOL_OPTIONS=-Duser.timezone=Europe/Moscow \
  -e DB_USERNAME=maison_app \
  -e DB_PASSWORD=clean-test-password \
  -e JWT_SECRET=clean-db-test-secret-at-least-32-characters \
  -e FRONTEND_ORIGIN=http://127.0.0.1:5173 \
  maison-parfums-backend:local >/dev/null

started=0
for _ in {1..60}; do
  if docker logs "$test_api" 2>&1 | rg -q 'Started MaisonParfumsApplication'; then
    started=1
    break
  fi
  if [[ "$(docker inspect -f '{{.State.Running}}' "$test_api")" != true ]]; then
    break
  fi
  sleep 1
done
if [[ "$started" != 1 ]]; then
  docker logs "$test_api" >&2
  exit 1
fi

result="$(docker exec "$test_db" psql -U maison_app -d maison_parfums -Atc \
  "SELECT (SELECT version FROM flyway_schema_history WHERE success ORDER BY installed_rank DESC LIMIT 1),
          (SELECT COUNT(*) FROM perfumes),
          (SELECT COUNT(*) FROM perfume_profiles),
          (SELECT COUNT(*) FROM offers),
          (SELECT COUNT(*) FROM batches)")"
printf 'version|perfumes|profiles|offers|batches\n%s\n' "$result"
[[ "$result" == '23|1696|1695|24|672' ]]

api_port="$(docker port "$test_api" 8080/tcp | awk -F: '{print $NF}')"
python3 "$(dirname "$0")/check-clean-api.py" "http://127.0.0.1:$api_port"

# Повторное заполнение учебного стенда не должно создавать вторую поставку.
for pass in 1 2; do
  docker exec -i "$test_db" psql -v ON_ERROR_STOP=1 -U maison_app -d maison_parfums < "$(dirname "$0")/demo-catalog.sql"
done
demo="$(docker exec "$test_db" psql -U maison_app -d maison_parfums -Atc \
  "SELECT COUNT(*), SUM(di.quantity) FROM delivery_items di JOIN deliveries d ON d.id=di.delivery_id
   WHERE d.delivery_number='DEMO-FRAGRANTICA-2026'")"
[[ "$demo" == '1023|5115' ]]
echo "Учебная поставка без повторов: $demo"
