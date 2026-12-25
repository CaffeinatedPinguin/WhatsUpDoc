#!/usr/bin/env bash
# Usage: run.sh <java|node|node-mount> <copy|mount> <command...>
# DEV_PORTS=1 publishes the ports of the service; DEV_BACKEND_URL points the dev server elsewhere.
set -euo pipefail

service=$1
mode=$2
shift 2

directory=.
case "$service" in
  node*) directory=frontend ;;
esac

options=(--rm -T)
if [ -n "${DEV_PORTS:-}" ]; then
  options+=(--service-ports)
fi
if [ -n "${DEV_BACKEND_URL:-}" ]; then
  options+=(-e "DEV_BACKEND_URL=$DEV_BACKEND_URL")
fi
# Testcontainers starts its cleanup container privileged, which userns-remap refuses; without it
# the test containers are still removed when the JVM exits.
if [ "$service" = java ] && [[ $(docker info --format '{{.SecurityOptions}}') == *name=userns* ]]; then
  options+=(-e TESTCONTAINERS_RYUK_DISABLED=true)
fi

# Relative paths only: Git Bash must not rewrite the paths meant for the container.
cd "$(dirname "$0")/../.."
export MSYS_NO_PATHCONV=1
exec docker compose -f ops/dev/compose.yaml run "${options[@]}" "$service" \
  sh /src/ops/dev/in-container.sh "$mode" "$directory" "$@"
