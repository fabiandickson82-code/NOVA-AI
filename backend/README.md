# NOVA AI Backend

FastAPI service for NOVA AI. The current API includes health reporting, a server-side OpenAI-compatible chat adapter, and SQLite-backed conversation history.

## Requirements

- Python 3.10+
- An API key and model endpoint from an OpenAI-compatible provider for live AI replies.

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
- `NOVA_AI_API_KEY`: private API key.
- `NOVA_AI_MODEL`: model identifier supported by that provider.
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
- `POST /api/v1/chat` — stateless compatibility endpoint.\n- `POST /api/v1/conversations` — create a conversation.\n- `GET /api/v1/conversations` — list saved conversations.\n- `GET /api/v1/conversations/{id}` — retrieve a conversation and its messages.\n- `POST /api/v1/conversations/{id}/messages` — send a message, include up to the last 20 saved messages as model context, and persist the user/assistant exchange.

The browser sends chat messages to the local API. Provider credentials are read only by the backend. Without provider configuration, chat returns HTTP 503 rather than inventing an AI response.

## Tests

From `backend/`:

```bash
pip install -r requirements.txt
pytest -q
```

The GitHub Actions workflow runs these tests on backend changes.

## Current limitations

SQLite conversation persistence is enabled by default at `backend/nova.db`; set `NOVA_DATABASE_PATH` to choose another location. This is currently a single-workspace development prototype: authentication and per-user access isolation are not implemented. Also not implemented: rate limiting, user quotas, streaming, backups, or production deployment. Do not expose this development server publicly.
