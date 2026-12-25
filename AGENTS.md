# AGENTS.md — whatsupdoc

GitOps-only uptime monitor: Java/Spring Boot backend, React/Vite status page, PostgreSQL.
One maintainer. Small on purpose: KISS, SOLID, DRY, AHA.

## Read when

| Task | Read |
|---|---|
| Behaviour, configuration, operations | `README.md`, `examples/whatsupdoc.yaml` |
| Scope, architecture, why something is missing | `docs/decisions/0001-gitops-monitor.md` |
| Status page layout | `docs/mockups/d-pigulki.html` |

## Structure

- `backend/` — modules are the packages under `dev.whatsupdoc`; `ArchitectureTest` holds the allowed
  dependencies. Other modules use only a module's top package; controllers live in `<module>.web`.
- `frontend/` — `app` composes, `features/<name>` behind `index.ts`, `shared` without app knowledge.
- `api/status.example.json` — the shape of `GET /api/status`; a backend and a frontend test read it.
- `ops/` — Make includes per host (`ops/make`), development containers (`ops/dev`), images and compose
  (`ops/app`, `ops/compose.yaml`).

## Local rules

- The configuration file is the only source of configuration: no accounts, no editing endpoint, no
  settings stored in the database. The one exception are pauses ordered over the API (ADR 0001).
- Endpoints that write need a bearer token from the file; everything not listed is denied.
- No native SQL: Spring Data JDBC repositories and `JdbcAggregateTemplate`.
- Time comes from the injected `Clock`; threads and executors exist only in the `runtime` module.
- One implementation needs no interface; do not add wrappers without a second user.
- A rule that can be checked statically becomes an ArchUnit, Checkstyle or lint rule.
- A call argument carries at most one method call.
- Frontend closed sets of strings are one `as const` object with a same-named type.
- Colours and sizes come from theme tokens; a state is colour, icon and text; every icon has a tooltip.
- The page is Polish and works on a phone (375 px wide, touch targets 44 px).
- Dependencies: a proven, maintained library for anything non-trivial or security-sensitive, write
  trivial things yourself; every new one needs the maintainer's approval.
- The repository is meant to be public: no local paths, personal data or names of other projects in
  files, commits or pull requests.
- Workflows use no `pull_request_target`, `workflow_run` or `issue_comment` and no secrets in pull
  requests.

## Development environment

- Run runtimes, builds and tests in Docker through the root `Makefile`.

## Verify

- `make check` before every pull request.

## Never

- Add a dependency without the maintainer's approval.
- Put a token or password into a committed file.
