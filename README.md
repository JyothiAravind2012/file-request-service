# File Request Service (Spring Boot + PostgreSQL)

## Run
0. Set your Claude key: `export ANTHROPIC_API_KEY=sk-ant-...`
   Optional Gemini fallback: `export GEMINI_API_KEY=...` (choose primary with `CHAT_PROVIDER=claude|gemini`, disable fallback with `CHAT_FALLBACK_ENABLED=false`)
1. Create the database: `CREATE DATABASE filerequestdb;`
2. Edit credentials in `src/main/resources/application.properties`
3. `mvn spring-boot:run`

Tables are created automatically (`ddl-auto=update`). `sql/schema.sql` has the same DDL.

## APIs
| Method | URL | Purpose |
|---|---|---|
| POST | /api/file-requests | Save a new file request (reference number auto generated) |
| PUT | /api/file-requests/{id} | Update a file request |
| GET | /api/file-requests/{id} | Get one file request for the UI |
| GET | /api/file-requests/drafts | List with status = Draft |
| GET | /api/file-requests/submitted | List with status = Submitted |
| POST | /api/file-requests/{id}/document | Upload or replace the document (multipart field `file`; PDF, image, text, Word; max 25 MB) |
| GET | /api/file-requests/{id}/document | Download or preview the stored document |
| POST | /api/assist/summarise?task=… | Turn letter text into advertisement copy, following the rules of `task` in `ai-instructions.yml` (body: `text` or `texts[]`, optional `notes[]` (reviewer suggestions that guide the summary), `department`, `advertisementType`) |
| POST | /api/assist/translate | Translate a short text (`text`, `target`: `en` or `ml`) with the `translate` instruction set |
| GET | /api/assist/tasks | AI task names and descriptions |
| GET/POST | /api/ai-instructions | List or create AI instruction sets |
| PUT/DELETE | /api/ai-instructions/{id} | Update or delete a set (task key is fixed; `common` cannot be deleted) |
| GET | /api/file-requests/{id}/notes | Notes on a request, oldest first |
| POST | /api/file-requests/{id}/notes | Add a note (`content`, `authorName`, `authorDesignation`) |

## Sample request
```json
{
  "subject": "Tender notice for road works",
  "issuingDepartment": "Public Works",
  "advertisementType": "Display",
  "receivedOn": "2026-12-09",
  "priority": "Urgent",
  "status": "Draft",
  "publicationFrom": "2026-12-15",
  "publicationTo": "2026-12-20",
  "mediaCategory": ["Newspaper", "Online", "Radio"],
  "summaryContent": "Short summary text",
  "associatedDocument": "/data/files/tender-123.pdf",
  "assigneeId": 12,
  "assigneeName": "A. Kumar"
}
```

## Login and chat

| Method | URL | Purpose |
|---|---|---|
| POST | /api/auth/login | `{ "username": "admin", "password": "admin123" }` returns `{ success, username, token }` |
| POST | /api/auth/logout | Invalidates the token |
| POST | /api/chat?task=chat | `{ "message": "...", "history": [ {"role":"user","content":"..."}, {"role":"assistant","content":"..."} ] }` returns `{ "reply": "..." }` |

Every `/api/**` call except login needs the header `Authorization: Bearer <token>`.
Users, token lifetime, CORS origins and Claude settings are all in `application.properties`.
`history` is optional; send earlier turns (oldest first) when you want follow-up questions to work.

## Parsed documents (pgvector)
Text parsed in the browser by pdf.js is sent to the service, split into ~1000 character chunks, embedded and stored in `document_chunks` (`vector` column, HNSW cosine index). The service runs `CREATE EXTENSION IF NOT EXISTS vector` and creates `documents` / `document_chunks` on startup.

**Database:** Postgres must be built with pgvector (install steps for Docker, Linux, macOS, Windows: see `PGVECTOR_SETUP.md`), for example `pgvector/pgvector:pg16` (see `docker-compose.yml` in the repo root). A plain `postgres` image cannot create the extension.

**Embeddings:** set these environment variables (or the `embedding.*` properties) to any OpenAI-compatible endpoint:
```
EMBEDDING_BASE_URL=http://localhost:11434/v1   # Ollama; OpenAI: https://api.openai.com/v1
EMBEDDING_MODEL=nomic-embed-text               # OpenAI: text-embedding-3-small
EMBEDDING_DIMENSIONS=768                       # OpenAI small: 1536
EMBEDDING_API_KEY=                             # OpenAI only
```
With `EMBEDDING_BASE_URL` empty, chunks are stored without vectors and search is unavailable. `EMBEDDING_DIMENSIONS` is fixed when `document_chunks` is first created; changing it later needs the table dropped.

| Method | URL | Purpose |
|---|---|---|
| POST | /api/documents | `{fileName, fileRequestId?, text}` store parsed text |
| POST | /api/documents/search | `{query, limit?}` nearest chunks by cosine similarity |

## AI instructions
`src/main/resources/ai-instructions.yml` holds the rules the AI follows for each task
(`chat`, `advertisement-summary` (default: compress keeping every point), `tender-summary`
(60 characters with tender no., last date, estimated cost) and `diary-summary` (catchy
motivational title, max 100 characters)). The client sends only the task
name (`?task=`); the server builds the system prompt from the task's `role`, the `common` rules and
the task's `rules`. The file seeds the `ai_instruction_sets` table on first start; after that the
rules are edited in the app under Setup > AI instruction sets and take effect immediately.

## Face Login

Endpoints: `GET/POST/DELETE /api/face/enroll` (signed in), `POST /api/face/identify` and
`POST /api/face/verify-passphrase` (public, rate limited per IP). Needs the pgvector extension; the
`face_descriptor` table is created at startup (also in `sql/schema.sql`). Descriptors are biometric
data: use HTTPS and DB/disk encryption, and restrict access to the table.

Settings in `application.properties` (`app.face.*`):

| Property | Default | Meaning |
|---|---|---|
| `enabled` (`FACE_LOGIN_ENABLED`) | `true` in the shipped file | Turns all face endpoints on or off (404 when off) |
| `max-distance` | 0.45 | Best match must be at most this far (L2) |
| `min-margin` | 0.07 | Second-best different user must be at least this much farther |
| `enroll-duplicate-distance` | 0.35 | Enrollment is refused if another user's face is this close |
| `pre-auth-ttl-seconds` | 120 | Life of the single-use pre-auth token |
| `max-failures` / `lockout-minutes` | 5 / 15 | Wrong passphrases before face login locks for that user |
| `rate-limit-per-minute` | 10 | Per IP, separately for identify and verify-passphrase |
| `token-secret` (`FACE_TOKEN_SECRET`) | random per start | 32+ characters; set it if you run more than one instance |

Run the tests with `mvn test` (matcher thresholds, token expiry and single use, lockout).

To tune thresholds, enroll yourself and a second person, then check distances in the identify
requests. Rate limiting uses the TCP peer address; behind a reverse proxy that is the proxy's
address, so configure the proxy to limit per client instead.
