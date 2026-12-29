#!/usr/bin/env bash
set -eu
cd "$(dirname "$0")"
./mvnw -q frontend:install-node-and-npm
export PATH="$PWD/target/node:$PATH"
npm --prefix frontend ci --no-audit --no-fund
./mvnw spring-boot:run &
api=$!
(cd frontend && exec node node_modules/vite/bin/vite.js --strictPort) &
web=$!
trap 'kill "$api" "$web" 2>/dev/null || true' EXIT
trap 'exit 130' INT TERM
wait -n "$api" "$web"
