# Installing pgvector

The service stores parsed document text in Postgres using the `vector` type from the [pgvector](https://github.com/pgvector/pgvector) extension. On startup it runs `CREATE EXTENSION IF NOT EXISTS vector`, which works only if the extension is already installed on the Postgres server. Pick one option below.

Requirements: PostgreSQL 13 or newer (the project is tested on 16). The database user must be allowed to create extensions (a superuser, or a trusted-extension owner on PG 13+).

## Option 1: Docker (easiest)

Run from the repo root. It starts Postgres 16 with pgvector on port 5433 with the credentials the service expects:

```bash
docker compose up -d
```

Or without compose:

```bash
docker run -d --name filereq-pg \
  -e POSTGRES_PASSWORD=postgres -e POSTGRES_DB=filerequestdb \
  -p 5433:5432 -v pgdata:/var/lib/postgresql/data \
  pgvector/pgvector:pg16
```

**Moving an existing plain `postgres` container to pgvector:** a plain image cannot add the extension, but the data directory is compatible if the major version matches.

1. Back up: `docker exec <container> pg_dump -U postgres -d filerequestdb > backup.sql`
2. Stop and rename the old container (keep it as a rollback): `docker stop <container> && docker rename <container> <container>-old`
3. Start `pgvector/pgvector:pg<same major version>` with the same volume, port and env vars.

Change the password in `docker-compose.yml` for anything other than local development.

## Option 2: Linux (apt, Debian/Ubuntu)

Use the PGDG repository if your distribution does not package it. Replace `16` with your Postgres major version.

```bash
sudo apt install postgresql-16-pgvector
```

## Option 3: macOS (Homebrew)

```bash
brew install pgvector
```

Homebrew builds against its own `postgresql@17`/`@18`. For another Postgres (for example Postgres.app), use Option 5.

## Option 4: Windows

Use Docker (Option 1), or build from source with Visual Studio C++ tools as described in the [pgvector Windows instructions](https://github.com/pgvector/pgvector#windows).

## Option 5: Build from source

Needs `git`, `make`, a C compiler and the Postgres server development headers (`postgresql-server-dev-16` on Debian/Ubuntu, `postgresql16-devel` on RHEL).

```bash
git clone --branch v0.8.0 https://github.com/pgvector/pgvector.git
cd pgvector
make
sudo make install    # set PG_CONFIG=/path/to/pg_config if you have several Postgres versions
```

## Enable it in the database

Restart Postgres if you installed from packages or source, then run once per database. The service also does this on startup.

```bash
psql -h localhost -p 5433 -U postgres -d filerequestdb -c "CREATE EXTENSION IF NOT EXISTS vector;"
```

Verify:

```bash
psql -h localhost -p 5433 -U postgres -d filerequestdb -c "\dx vector"
psql -h localhost -p 5433 -U postgres -d filerequestdb -c "SELECT '[1,2,3]'::vector;"
```

You should see the `vector` extension listed and the vector printed back.

## Common errors

| Error | Cause and fix |
|---|---|
| `extension "vector" is not available` / `could not open extension control file` | pgvector is not installed for this Postgres server, or it was installed for a different major version. Reinstall for the version that is running (`SHOW server_version;`), then restart. |
| `permission denied to create extension "vector"` | Connect as a superuser, or have one run `CREATE EXTENSION vector;` in the database once. |
| `expected 768 dimensions, not 1536` (or similar) | `EMBEDDING_DIMENSIONS` does not match the model, or does not match the existing `document_chunks` table. The column size is fixed when the table is created. Fix the setting, or drop `document_chunks` (and re-ingest) if you change models. |

## Next step: embeddings

pgvector only stores and searches vectors. The service still needs an embedding model; see "Parsed documents (pgvector)" in `README.md` for the `EMBEDDING_*` settings (Ollama or OpenAI).
