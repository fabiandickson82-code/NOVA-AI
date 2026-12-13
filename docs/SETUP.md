# NOVA AI — Development Setup

This guide describes the repository as it currently exists. It does not imply that every provider integration is configured.

## Requirements

- Python 3.10 or newer (CI currently tests Python 3.12).
- Git.
- A modern browser.
- Node.js only for the frontend JavaScript syntax check in CI.
- Optional: Ollama or an OpenAI-compatible hosted model endpoint.

## 1. Clone and prepare the backend

```bash
git clone https://github.com/fabiandickson82-code/NOVA-AI.git
cd NOVA-AI
python -m venv .venv
```

Activate the virtual environment.

Windows PowerShell:
```powershell
.venv\Scripts\Activate.ps1
```

macOS/Linux:
```bash
source .venv/bin/activate
```

Install dependencies and create local configuration:
```bash
python -m pip install --upgrade pip
pip install -r backend/requirements.txt
cp backend/.env.example backend/.env
```

On Windows, copy the example with:
```powershell
Copy-Item backend/.env.example backend/.env
```

Edit `backend/.env`. Never commit real API keys.

## 2. Configure a chat provider

For a local Ollama instance on the same computer as the backend:
```env
NOVA_AI_BASE_URL=http://127.0.0.1:11434/v1
NOVA_AI_API_KEY=
NOVA_AI_MODEL=llama3.2
```

For a hosted OpenAI-compatible provider, use its documented HTTPS base URL, private API key and model identifier. Do not put credentials in `frontend/app.js`.

## 3. Start the API

```bash
cd backend
uvicorn app.main:app --reload --host 127.0.0.1 --port 8000
```

- Health: http://127.0.0.1:8000/health
- Interactive API documentation: http://127.0.0.1:8000/docs

## 4. Start the web client

In a second terminal, from the repository root:
```bash
python -m http.server 5173 --directory frontend
```

Open http://127.0.0.1:5173.

The frontend defaults to the API at `http://127.0.0.1:8000`. For a different API origin, set `window.NOVA_API_BASE` before loading `app.js` using a deployment-specific configuration file. Configure the backend CORS allowlist to match the frontend origin.

## 5. Run checks

```bash
cd backend
PYTHONPATH=. pytest -q
node --check ../frontend/app.js
```

GitHub Actions runs the backend test suite and frontend JavaScript syntax check on relevant pushes and pull requests.

## Security notes

- Keep `backend/.env` private; the root and backend ignore rules exclude environment files.
- Do not expose a development server directly to the public internet.
- Use HTTPS, trusted CORS origins and allowed hosts in production.
- Use persistent managed storage and tested backups before production.
- SQLite local data is not a substitute for production backup and recovery.
- The current app is not yet production-hardened; see `backend/README.md` and `ROADMAP.md` for known limitations.
