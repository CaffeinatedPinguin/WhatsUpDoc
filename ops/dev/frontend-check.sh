#!/bin/sh
# Runs inside the node container, in the frontend directory of a fresh copy.
set -eu

manager=$(node -p 'require("./package.json").packageManager')
pnpm() {
  npx --yes "$manager" --store-dir /pnpm-store "$@"
}

pnpm install --frozen-lockfile
pnpm run format:check
pnpm run lint
pnpm run typecheck
pnpm run test
pnpm run build
