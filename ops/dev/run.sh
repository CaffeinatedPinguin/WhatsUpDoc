#!/usr/bin/env bash
# Usage: run.sh <java|node|node-mount> <copy|mount> <command...>
# DEV_PORTS=1 publishes the ports of the service.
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

# Relative paths only: Git Bash must not rewrite the paths meant for the container.
cd "$(dirname "$0")/../.."
export MSYS_NO_PATHCONV=1
exec docker compose -f ops/dev/compose.yaml run "${options[@]}" "$service" \
  sh /src/ops/dev/in-container.sh "$mode" "$directory" "$@"
