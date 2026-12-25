#!/bin/sh
# Runs a command inside a development container.
#   copy  <dir> <command...>  works on a fresh copy of the sources (fast on Windows, never writes the checkout)
#   mount <dir> <command...>  works on the checkout itself (for formatting and lockfile updates)
set -eu

mode=$1
directory=$2
shift 2

if [ "$mode" = copy ]; then
  mkdir -p /work
  cd /src
  # Through a file: sh has no pipefail, so a pipe would hide a source file that could not be read.
  tar --exclude=./.git --exclude=.env --exclude=db.env --exclude=secrets.env --exclude=node_modules --exclude=target --exclude=dist -cf /tmp/sources.tar .
  tar -xf /tmp/sources.tar -C /work
  cd "/work/$directory"
else
  cd "/src/$directory"
fi

# pnpm is pinned in package.json; npx fetches exactly that version.
if [ "$1" = pnpm ]; then
  shift
  manager=$(node -p 'require("./package.json").packageManager')
  set -- npx --yes "$manager" --store-dir /pnpm-store "$@"
fi

exec "$@"
