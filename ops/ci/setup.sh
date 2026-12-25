#!/usr/bin/env bash
# The compose file needs a database password; this database lives for one CI run.
set -euo pipefail
echo "POSTGRES_PASSWORD=ci-only" >> "$GITHUB_ENV"
