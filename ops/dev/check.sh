#!/usr/bin/env bash
# Usage: check.sh [backend] [frontend]; without arguments both.
# The sides run at the same time, each on a fresh copy of the sources, and their logs follow one another.
set -uo pipefail

root=$(cd "$(dirname "$0")/../.." && pwd)
logs=$(mktemp -d)
trap 'rm -rf "$logs"' EXIT

backend() {
  bash "$root/ops/dev/run.sh" java copy ./mvnw -B -ntp verify
}

frontend() {
  bash "$root/ops/dev/run.sh" node copy sh -c 'sh /src/ops/dev/frontend-check.sh'
}

if [ "$#" -eq 0 ]; then
  set -- backend frontend
fi

pids=()
for side in "$@"; do
  "$side" >"$logs/$side.log" 2>&1 &
  pids+=("$!")
done

status=0
for pid in "${pids[@]}"; do
  wait "$pid" || status=1
done
for side in "$@"; do
  cat "$logs/$side.log"
done
exit "$status"
