#!/usr/bin/env bash
# Usage: run.sh <java|node> <copy|mount> <command...>
set -euo pipefail

service=$1
mode=$2
shift 2

directory=.
if [ "$service" = node ]; then
  directory=frontend
fi

# Relative paths only: Git Bash must not rewrite the paths meant for the container.
cd "$(dirname "$0")/../.."
export MSYS_NO_PATHCONV=1
exec docker compose -f ops/dev/compose.yaml run --rm -T "$service" \
  sh /src/ops/dev/in-container.sh "$mode" "$directory" "$@"
