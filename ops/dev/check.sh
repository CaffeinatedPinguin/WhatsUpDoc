#!/usr/bin/env bash
# The whole verification: backend and frontend at the same time, logs printed one after the other.
set -uo pipefail

root=$(cd "$(dirname "$0")/../.." && pwd)
logs=$(mktemp -d)
trap 'rm -rf "$logs"' EXIT

bash "$root/ops/dev/run.sh" java copy ./mvnw -B -ntp verify >"$logs/backend.log" 2>&1 &
backend=$!
bash "$root/ops/dev/run.sh" node copy sh -c 'sh /src/ops/dev/frontend-check.sh' >"$logs/frontend.log" 2>&1 &
frontend=$!

status=0
wait "$backend" || status=1
wait "$frontend" || status=1
cat "$logs/backend.log" "$logs/frontend.log"
exit "$status"
