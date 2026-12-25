# WhatsUpDoc

A small uptime monitor configured only by a file in git. It checks HTTP(S) addresses and TCP ports,
waits for heartbeats of your jobs, shows one public status page and can collect the statuses of other
instances. No accounts, no login, no settings in the browser.

**Status:** not released yet. Maintained by one person, best effort.

## Start

```sh
cp ops/db.env.example ops/db.env   # set POSTGRES_PASSWORD
cp ops/.env.example ops/.env       # the tokens your configuration names
cd ops
docker compose up -d --build
```

The page is at <http://localhost:8080> and shows the checks of
[examples/whatsupdoc.yaml](examples/whatsupdoc.yaml).

Secrets live in two files that git ignores: `ops/db.env` holds `POSTGRES_PASSWORD`, `ops/.env` the tokens the
configuration names, which the database never sees. Templates: [ops/db.env.example](ops/db.env.example),
[ops/.env.example](ops/.env.example).

Your own configuration file, another port or a fixed release go to `ops/compose.override.yaml`, which
git ignores too: copy [ops/compose.override.yaml.example](ops/compose.override.yaml.example) and keep
what you need. Compose reads it by itself when run from `ops/`, and so does `make`.

The commands above build from the sources. After the first release the published images run without a
build: `docker compose pull`, then `docker compose up -d --no-build`, both in `ops/`.

Every service runs without root, also under the `userns-remap` setting of Docker, so the configuration file
must be readable by every user (`chmod 644`). It holds no secrets.

Run one backend per database.

## Configuration

The annotated example [examples/whatsupdoc.yaml](examples/whatsupdoc.yaml) shows every section.

- A change applies after a restart: `docker compose restart backend` in `ops/`.
- A misspelled field, an impossible value (cron, port range, duration), a repeated id or a token whose
  `${VARIABLE}` is not set stops the start with a message that names the problem.
- The key of an entry is its permanent id. Renaming it starts a new history.
- Secrets never belong in the file: write `${NAME}` and set `NAME` in `ops/.env`.

## What is checked

| Kind | Up when | Down when |
|---|---|---|
| `http` | within `timeout` the answer has a status in `expected-status`, or one not in `unexpected-status` | after `failure-threshold` failures in a row |
| `ports` | every port is `open` (or every one `closed`) | after `failure-threshold` failures in a row; the message lists the ports, or says that the host cannot be reached |
| `heartbeats` | the job reports success | at once, see below |

An `http` check takes one of the two: `expected-status: [201]` (the default is `[200]`) or the negation
`unexpected-status: [200]`. With the negation, or when a redirect status is expected, redirects are not
followed. For ports the choice is `expect: open` or `expect: closed`.

An HTTPS check turns to a warning `certificate-warning` before the certificate expires.
During a `maintenance` window no notification is sent and the time does not count against
availability. A failure that outlasts the window or a pause is announced when it ends.

## Heartbeats

A job calls the instance with the `heartbeat-token`:

| Call | Meaning |
|---|---|
| `POST /api/heartbeats/<id>/start` | the job started |
| `POST /api/heartbeats/<id>/success` | it finished; enough on its own, without `start` |
| `POST /api/heartbeats/<id>/fail` | it failed; the body is the message (up to 1000 bytes) |

The job is down when no call arrives by the cron time plus `grace`, when a started run does not finish
within `max-duration`, after `fail`, and after a second `start` before the first run finished.

One call answers one deadline. A success after the deadline turns the job green again and the miss stays
in the history; a run that took longer than `max-duration` stays failed even when it then succeeds.

```sh
url=https://status.example.org/api/heartbeats/backup
ping() {
  curl -fsS --retry 5 --retry-connrefused -X POST \
    -H "Authorization: Bearer $HEARTBEAT_TOKEN" "$@"
}

ping "$url/start"
if output=$(./backup.sh 2>&1); then
  ping "$url/success"
else
  printf '%s' "$output" | tail -c 1000 | ping --data-binary @- "$url/fail"
fi
```

## Planned work

Besides the `maintenance` windows of the file, a script can pause checks with the `pause-token`, for
example around a deployment. A paused check shows as planned work, sends nothing and does not count
against availability. The pause survives a restart.

| Call | Meaning |
|---|---|
| `PUT /api/pause` | pause everything of this instance |
| `PUT /api/pause/<id>` | pause one check |
| `DELETE /api/pause/<id>` | end the pause of one check |
| `DELETE /api/pause` | end all pauses |

Add `?for=2h` (or `30m`, `1d`) to a `PUT` and the pause ends by itself.

```sh
curl -fsS -X PUT -H "Authorization: Bearer $PAUSE_TOKEN" "https://status.example.org/api/pause?for=30m"
curl -fsS -X DELETE -H "Authorization: Bearer $PAUSE_TOKEN" https://status.example.org/api/pause
```

## History

The page shows the last day, week, month, three months or year. Single results are kept for
`retention.results` (14 days), the daily counts for `retention.summaries` (400 days).

## Notifications

A change between working, warning and down is sent to every channel under `notifications`. The first
channel is [Pushover](https://pushover.net). A message that cannot be delivered is retried for 24 hours.

## Several instances

An instance in another network sends its statuses to a central one, in one direction only:

```yaml
# sender                                   # receiver
whatsupdoc:                                whatsupdoc:
  push:                                      sources:
    url: https://status.example.org            office:
    token: ${PUSH_TOKEN}                         token: ${OFFICE_TOKEN}
                                                 stale-after: 5m
```

Both variables hold the same token, and every sender has its own. The sender keeps results until the
receiver confirms them, so a broken connection loses nothing within the retention time. A sender
that is silent longer than `stale-after` shows "no data" and causes one notification. Each instance
alerts for its own checks; do not check the same target from both.

To try it on one machine:

```sh
cp examples/two-instances/.env.example examples/two-instances/.env
cp examples/two-instances/db.env.example examples/two-instances/db.env
docker compose -f examples/two-instances/compose.yaml up -d --build
```

The hub is at <http://localhost:8080>, the office at <http://localhost:8081>.

## Releases

Set the new version in `pom.xml`, `backend/pom.xml` and `frontend/package.json`, merge, and push the
tag `vX.Y.Z` of that commit on `main`. CI then checks everything again, publishes
`whatsupdoc-backend` and `whatsupdoc-frontend` to GHCR and creates the GitHub release. A published
release cannot be changed.

## Before you expose it

- The page is public and shows names, addresses, ports and error messages. Keep it in your network or
  behind a VPN or an authenticating reverse proxy if that is too much.
- The application speaks plain HTTP. Put a reverse proxy with TLS in front of it before tokens cross a
  network you do not control.
- Use long random tokens, for example `openssl rand -hex 32`.

## Development

Everything runs in containers; you need Docker, Git and GNU make.

```sh
make          # list the commands
make check    # backend and frontend: formatting, static checks, tests, build
make fast     # only the sides changed since origin/main (BASE=... for another)
make format   # rewrite the sources with the formatters
make up       # build and start the app (creates the env files if missing), then `make logs`, `make down`
make dev      # page with hot reload on http://localhost:5173, against the app of `make up`
make run S=java A="test -pl backend"   # Maven, or pnpm with S=node, in a container
```

See [AGENTS.md](AGENTS.md) for the structure and the rules.

## License

[AGPL-3.0-or-later](LICENSE)
