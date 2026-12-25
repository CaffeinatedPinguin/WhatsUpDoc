# Everything runs in containers; this file only starts them. ARGS adds arguments.

# On Windows a plain "bash" may be the one of WSL, so the one of Git is named.
ifeq ($(OS),Windows_NT)
BASH := "C:/Program Files/Git/bin/bash.exe"
else
BASH := bash
endif

RUN := $(BASH) ops/dev/run.sh

.PHONY: help check backend frontend format in

help:
	@echo make check     backend and frontend checks in parallel
	@echo make backend   compile, test and static checks of the backend
	@echo make frontend  format, lint, types, test and build of the frontend
	@echo make format    rewrite the sources with the formatters
	@echo make in ARGS=...  a command in a container, such as node copy pnpm test

# Both at the same time, each on a fresh copy of the sources.
check:
	@$(BASH) ops/dev/check.sh

backend:
	@$(RUN) java copy ./mvnw -B -ntp verify $(ARGS)

frontend:
	@$(RUN) node copy sh -c "sh /src/ops/dev/frontend-check.sh"

format:
	@$(RUN) java mount ./mvnw -B -ntp -q spotless:apply
	@$(RUN) node mount npx --yes prettier@3.10.2 --write .

in:
	@$(RUN) $(ARGS)
