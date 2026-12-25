#!/usr/bin/env bash
# Starts the built images and asks the page and the API for an answer.
set -euo pipefail
docker compose up -d --no-build --wait --wait-timeout 120
curl -fsS --retry 10 --retry-all-errors "http://localhost:${WHATSUPDOC_PORT:-8080}/healthz"
curl -fsS "http://localhost:${WHATSUPDOC_PORT:-8080}/api/status" > /dev/null
curl -fsS "http://localhost:${WHATSUPDOC_PORT:-8080}/" > /dev/null
