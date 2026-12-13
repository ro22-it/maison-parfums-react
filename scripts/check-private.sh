#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
suffix="$(date +%s)-$$"
network="maison-private-test-$suffix"
db="maison-private-db-$suffix"
api="maison-private-api-$suffix"
cleanup() {
  docker rm -f "$api" "$db" >/dev/null 2>&1 || true
  docker network rm "$network" >/dev/null 2>&1 || true
}
trap cleanup EXIT
password="$(openssl rand -hex 20)"
hash="$(printf '%s' "$password" | docker run --rm -i caddy:2-alpine caddy hash-password)"
docker network create "$network" >/dev/null
docker run -d --name "$db" --network "$network" -e POSTGRES_USER=maison_app \
  -e POSTGRES_DB=maison_parfums -e POSTGRES_PASSWORD=temporary postgres:16-alpine >/dev/null
for _ in {1..60}; do
  if docker exec "$db" pg_isready -U maison_app -d maison_parfums >/dev/null 2>&1; then break; fi
  sleep 1
done
docker create --name "$api" --network "$network" -p 127.0.0.1::8080 \
  -e DB_URL="jdbc:postgresql://$db:5432/maison_parfums" -e DB_USERNAME=maison_app -e DB_PASSWORD=temporary \
  -e JWT_SECRET="$(openssl rand -hex 32)" -e SPRING_FLYWAY_LOCATIONS=classpath:db/migration,filesystem:/server-migrations \
  -e SPRING_FLYWAY_PLACEHOLDERS_MANAGERHASH="$hash" maison-parfums-backend:local >/dev/null
docker cp deploy/migrations "$api:/server-migrations"
docker start "$api" >/dev/null
port="$(docker port "$api" 8080/tcp | awk -F: '{print $NF}')"
for _ in {1..150}; do
  if curl -sf --max-time 4 "http://127.0.0.1:$port/api/v1/perfumes?page=0&size=1" >/dev/null; then break; fi
  if [[ "$(docker inspect -f '{{.State.Running}}' "$api")" != true ]]; then
    docker logs "$api" 2>&1 | grep -E 'ERROR|Caused by' | head -6
    exit 1
  fi
  sleep 1
done
login() {
  printf '{"email":"manager@maison.test","password":"%s"}' "$1" | curl -sS -o /dev/null -w '%{http_code}' \
    -H 'Content-Type: application/json' --data-binary @- "http://127.0.0.1:$port/api/v1/auth/login"
}
[[ "$(login manager123)" == 401 ]]
[[ "$(login "$password")" == 200 ]]
echo 'Пароль из учебной миграции отклонён, новый пароль принят.'
docker exec "$db" createdb -U maison_app restored
docker exec "$db" pg_dump -U maison_app -d maison_parfums -Fc | docker exec -i "$db" pg_restore -U maison_app -d restored --exit-on-error
[[ "$(docker exec "$db" psql -U maison_app -d restored -Atc 'SELECT COUNT(*) FROM perfumes')" == 1696 ]]
echo 'Резервная копия восстановлена в отдельной БД, 1696 позиций.'
