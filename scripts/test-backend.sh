#!/usr/bin/env bash
set -euo pipefail

project_dir="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
build_dir="$(mktemp -d /tmp/maison-backend-test.XXXXXX)"
trap 'rm -rf "$build_dir"' EXIT

# Docker Desktop не всегда принимает кириллицу в пути к контексту сборки.
cp -R "$project_dir/backend/." "$build_dir/"
if ! docker image inspect maison-parfums-build:test >/dev/null 2>&1; then
  docker buildx build --load --target build -t maison-parfums-build:test "$build_dir"
fi
docker run --rm -v "$build_dir:/app" -w /app maison-parfums-build:test mvn test
