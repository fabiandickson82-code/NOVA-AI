# NOVA AI Backend

FastAPI service for NOVA AI. The current API includes health reporting, a server-side OpenAI-compatible chat adapter, and SQLite-backed conversation history.

## Requirements

- Python 3.10+
- A local Ollama installation or an OpenAI-compatible hosted provider for live AI replies.

## Run locally

From the repository root:

```bash
python -m venv .venv
```

Activate the environment, then:

```bash
pip install -r backend/requirements.txt
```

Copy `backend/.env.example` to `backend/.env`, then set the provider environment variables there (never commit real keys):

- `NOVA_AI_BASE_URL`: provider API base URL, for example the provider's documented OpenAI-compatible base URL.
- `NOVA_AI_API_KEY`: private API key; optional for local Ollama.
- `NOVA_AI_MODEL`: model identifier supported by that provider.

### Free local AI with Ollama

NOVA can connect to Ollama on the same computer without a paid API key. Install Ollama on the computer that will run the backend, download a model (for example `ollama pull llama3.2`), then set:

```env
NOVA_AI_BASE_URL=http://127.0.0.1:11434/v1
NOVA_AI_API_KEY=
NOVA_AI_MODEL=llama3.2
```

Start Ollama and the NOVA backend on that same computer. The model runs on that computer, so speed depends on its RAM/CPU/GPU. `127.0.0.1` on a phone or hosted server refers to that device/server, not the computer running Ollama. For a remotely hosted NOVA backend, use a securely reachable provider endpoint; do not expose Ollama directly to the public internet.
- `NOVA_ALLOWED_ORIGINS`: comma-separated trusted frontend origins.

Start the API:

```bash
cd backend
uvicorn app.main:app --reload --host 127.0.0.1 --port 8000
```

API docs: `http://127.0.0.1:8000/docs`  
Health: `http://127.0.0.1:8000/health`

Start the frontend in a second terminal from the repository root:

```bash
python -m http.server 5173 --directory frontend
```

Open `http://127.0.0.1:5173`.

## Endpoints

- `GET /health` — process health.
- `POST /api/v1/auth/register` — create an account and return a session token.
- `POST /api/v1/auth/login` — sign in and return a session token.
- `GET /api/v1/auth/me` — validate the current session.
- `POST /api/v1/auth/logout` — revoke the current session.
- `POST /api/v1/chat` — stateless compatibility endpoint.\n- `POST /api/v1/conversations` — create a conversation.\n- `GET /api/v1/conversations` — list saved conversations.\n- `GET /api/v1/conversations/{id}` — retrieve a conversation and its messages.\n- `POST /api/v1/conversations/{id}/messages` — send a message, include up to the last 20 saved messages as model context, and persist the user/assistant exchange.

Protected conversation endpoints require `Authorization: Bearer <access_token>`. Passwords are stored as salted PBKDF2-HMAC-SHA256 hashes; only SHA-256 hashes of random session tokens are stored. Sessions expire after seven days and logout revokes the current token. The frontend keeps the token in `sessionStorage` for the current browser tab session. The browser sends chat messages to the local API. Provider credentials are read only by the backend. Without provider configuration, chat returns HTTP 503 rather than inventing an AI response.

## Tests

From `backend/`:

```bash
pip install -r requirements.txt
pytest -q
```

The GitHub Actions workflow runs these tests on backend changes.

## Production security baseline

The API adds browser security headers (`nosniff`, frame denial, referrer policy and a restrictive permissions policy), HTTPS HSTS when served directly over HTTPS, and throttles repeated failed login attempts (10 per client IP per 60-second window). Set `NOVA_ALLOWED_HOSTS` to a comma-separated list of production hostnames to enable host-header validation. Leave it empty only for local development.

The failed-login limiter is process-local and resets on restart; it is a basic single-process safeguard, not a replacement for a shared Redis/API-gateway limiter in multi-worker or horizontally scaled production. Deploy behind a trusted HTTPS reverse proxy, configure trusted CORS origins and allowed hosts, keep secrets in the hosting platform's secret store, and use persistent managed storage with backups.

## Current limitations

SQLite conversation persistence is enabled by default at `backend/nova.db`; set `NOVA_DATABASE_PATH` to choose another location. Authentication and per-user conversation isolation are now implemented for the prototype. This is not production-hardened: rate limiting, account recovery, email verification, multi-factor authentication, secure cookie-based sessions, user quotas, streaming, backups, and production deployment are not implemented. Configure HTTPS and trusted CORS origins before any hosted use. Existing conversations created before account ownership was added have a null owner and are not visible to new accounts. Do not expose this development server publicly.

## Document workspace

Authenticated document endpoints are available under `/api/v1/documents`:

- `POST /api/v1/documents` — upload UTF-8 TXT, MD, CSV or JSON using multipart field `file`.
- `GET /api/v1/documents` — list the signed-in user's files.
- `DELETE /api/v1/documents/{document_id}` — delete a file owned by the signed-in user.
- `POST /api/v1/documents/{document_id}/ask` — ask the configured AI provider about a stored document.

Uploads are limited to 1 MiB each. JSON files are validated before storage. Document records are scoped to their owner; other users cannot list, analyze or delete them. AI analysis includes at most the first 30,000 characters of a document to keep provider requests bounded. The provider must be configured for document questions; uploads and listing work without a live model.

## Supported document formats

The authenticated document workspace accepts UTF-8 TXT, Markdown, CSV and JSON, plus PDF, DOCX and XLSX. Each upload is limited to 1 MiB. PDF text extraction does not perform OCR; scanned image-only PDFs may return a no-readable-text error. Password-protected PDFs are rejected. DOCX paragraphs and tables and XLSX worksheet cell values are extracted; macros and formulas are not executed (cached cell values are read).

- `POST /api/v1/documents/{document_id}/summarize` — generate an AI summary.
- `POST /api/v1/documents/ask-multiple` — ask one question across 1–10 owned documents using JSON fields `document_ids` and `question`.

Analysis context is capped at 30,000 characters across the selected documents. A configured server-side AI provider is required for summaries and questions.



## Research workspace

NOVA Research uses a trusted SearXNG JSON API endpoint. Set `NOVA_SEARCH_BASE_URL` in the backend `.env` file to the base URL of an instance you operate or trust (for example, `https://search.example.org`). Local development may use `http://127.0.0.1` or `http://localhost`; remote endpoints must use HTTPS. The API does not fetch arbitrary result URLs; it stores only the returned title, URL and snippet. Search history and results are private to each account.

- `POST /api/v1/research/search` — search with JSON `query` and optional `limit` (1–10).
- `GET /api/v1/research/history` — list recent searches.
- `GET /api/v1/research/{research_id}` — retrieve saved results.
- `DELETE /api/v1/research/{research_id}` — delete a saved search.
- `POST /api/v1/research/{research_id}/summarize` — synthesize saved snippets with the configured AI provider.

Search works without a configured AI model when SearXNG is available. AI synthesis requires the server-side AI provider. Search results are untrusted source material; check the linked sources before relying on claims.

## Code Studio

Authenticated Code Studio endpoints are available under `/api/v1/code`:

- `GET /files` — list the signed-in user's source files.
- `POST /files` — create a source file with JSON fields `filename` and `content`.
- `GET /files/{file_id}` — read a file owned by the signed-in user.
- `PUT /files/{file_id}` — update an owned file.
- `DELETE /files/{file_id}` — delete an owned file.
- `POST /check` — static syntax validation for Python (AST parse) and JSON. JavaScript, TypeScript, HTML, CSS, SQL and shell currently return an explicit limited-validation status.
- `POST /assist` — ask the configured AI provider to explain, review or suggest a fix for source code. JSON fields: `action` (`explain`, `review`, or `fix`), `filename`, `code`, and optional `question`.

Files are private per account, limited to 100 KB, and restricted to source/documentation extensions. Code is not executed by the server. Static parsing does not execute Python code; AI suggestions are not a substitute for running a proper test suite. AI assistance requires a configured provider and treats code as untrusted input.


## Memory Library

NOVA's user-controlled Memory Library is available under `/api/v1/memory`. Memories are created explicitly by the signed-in user; this version does not silently extract or auto-save personal details from chats.

- `POST /api/v1/memory` — create a memory with `title`, `content`, optional `category` and `tags`.
- `GET /api/v1/memory` — list memories; supports `q`, `category` and `limit` filters.
- `GET /api/v1/memory/{memory_id}` — read one owned memory.
- `PUT /api/v1/memory/{memory_id}` — edit an owned memory.
- `PATCH /api/v1/memory/{memory_id}/pin?pinned=true|false` — pin or unpin a memory.
- `DELETE /api/v1/memory/{memory_id}` — permanently delete an owned memory.

Each account can store up to 500 memories. A memory supports a 120-character title, 5,000-character content and up to 10 tags. Saved memories are private to their owner and are never shared across accounts. Up to eight most recently updated/pinned memories are included as context in that user's conversation requests. Deleting a memory removes it from future context; it does not rewrite prior chat transcripts. Automatic memory extraction, expiry controls, export and semantic/vector search are not implemented yet.
