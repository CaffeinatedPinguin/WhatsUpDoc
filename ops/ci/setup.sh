#!/usr/bin/env bash
# The compose file reads ops/.env and ops/db.env; the database of this run lives only for the run.
set -euo pipefail
cp ops/.env.example ops/.env
cp ops/db.env.example ops/db.env
