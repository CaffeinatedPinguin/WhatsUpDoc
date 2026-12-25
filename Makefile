# Everything runs in containers; this file only starts them. `make` lists the commands.

ifeq ($(OS),Windows_NT)
include ops/make/windows.mk
else
include ops/make/debian.mk
endif
.SHELLFLAGS := -eu -o pipefail -c

# Export literal arguments so neither Make nor the shell evaluates their contents.
override S := $(value S)
override A := $(value A)
override BASE := $(value BASE)
export S A BASE

# Run from ops/, so compose also reads ops/compose.override.yaml.
APP := cd ops && docker compose

.PHONY: help up down logs build dev check fast format run

help: ## Show available commands.
	@awk 'BEGIN { FS = ":.*## " } /^[a-z]+:.*## / { printf "  %-8s %s\n", $$1, $$2 }' Makefile

ops/.env:
	cp ops/.env.example ops/.env

ops/db.env:
	cp ops/db.env.example ops/db.env

up: ops/.env ops/db.env ## Build and start the app from the sources, then wait for it (secrets in ops/db.env and ops/.env).
	$(APP) up -d --build --wait --wait-timeout 180

down: ops/.env ops/db.env ## Stop the app and keep its data.
	$(APP) down

logs: ops/.env ops/db.env ## Follow the application logs.
	$(APP) logs --tail 100 -f

build: ops/.env ops/db.env ## Build both images, or one with S=backend or S=frontend.
	@case "$$S" in ''|backend|frontend) ;; *) echo 'make: S must be backend or frontend' >&2; exit 2 ;; esac
	$(APP) build $$S

dev: ## Start the page with hot reload on port 5173, against the app of `make up`.
	@bash ops/dev/run.sh node-mount mount pnpm install --frozen-lockfile
	@DEV_PORTS=1 bash ops/dev/run.sh node-mount mount pnpm dev --host 0.0.0.0

check: ## Check the backend and the frontend, both at the same time.
	@bash ops/dev/check.sh

fast: ## Check only the sides changed since BASE (default origin/main).
	@bash ops/dev/fast.sh "$${BASE:-origin/main}"

format: ## Rewrite the sources with the formatters.
	@bash ops/dev/run.sh java mount ./mvnw -B -ntp -q spotless:apply
	@bash ops/dev/run.sh node-mount mount pnpm install --frozen-lockfile
	@bash ops/dev/run.sh node-mount mount pnpm run format

run: ## Run Maven or pnpm: S=java|node A="arguments".
	@case "$$S" in \
	  java) service=java tool=./mvnw ;; \
	  node) service=node-mount tool=pnpm ;; \
	  *) echo 'make: S is required and must be java or node' >&2; exit 2 ;; \
	esac; \
	set -f; IFS=$$' \t\n'; bash ops/dev/run.sh "$$service" mount "$$tool" $$A
