#!/usr/bin/env bash
set -euo pipefail

project_dir="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
build_dir="$(mktemp -d /tmp/maison-backend.XXXXXX)"
trap 'rm -rf "$build_dir"' EXIT

# Docker Desktop не всегда принимает кириллицу в пути к контексту сборки.
cp -R "$project_dir/backend/." "$build_dir/"
docker buildx build --load -t maison-parfums-backend:local "$build_dir"
docker compose -f "$project_dir/backend/docker-compose.yml" up -d --no-build
