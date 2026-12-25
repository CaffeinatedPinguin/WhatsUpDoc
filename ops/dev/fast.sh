#!/usr/bin/env bash
# Usage: fast.sh <BASE>. Checks only the sides that differ from BASE, uncommitted files included.
set -euo pipefail

cd "$(dirname "$0")/../.."

# An unknown BASE still gives a safe answer: everything is checked.
if ! git rev-parse --verify -q "$1^{commit}" >/dev/null; then
  echo "fast.sh: unknown base $1, running full checks" >&2
  exec bash ops/dev/check.sh
fi

tracked=$(git diff --name-only --no-renames "$1")
untracked=$(git ls-files --others --exclude-standard)
changed="$tracked
$untracked"

sides=()
if grep -qE '^(backend/|api/|config/|\.mvn/|mvnw|pom\.xml|lombok\.config|ops/dev/|ops/make/|Makefile)' <<<"$changed"; then
  sides+=(backend)
fi
if grep -qE '^(frontend/|api/|ops/dev/|ops/make/|Makefile)' <<<"$changed"; then
  sides+=(frontend)
fi

if [ "${#sides[@]}" -eq 0 ]; then
  echo "fast.sh: nothing changed that the checks cover"
  exit 0
fi
echo "fast.sh: checking ${sides[*]}"
exec bash ops/dev/check.sh "${sides[@]}"
