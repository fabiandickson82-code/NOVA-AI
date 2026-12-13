# NOVA AI

**Your Intelligent AI Assistant**  
Version: 1.0 (prototype)  
Architecture: Hybrid AI System (FastAPI + OpenAI-compatible providers + SQLite)  
Project status: Working web UI + authenticated backend with chat, conversations, documents, code studio, memory, research, usage metering and subscription scaffolding.

NOVA AI is an intelligent assistant with chat, document understanding, coding help, memory, image understanding, voice, web research, administration, and subscription capabilities.

## Quick start

```bash
# 1. Clone and create virtualenv
git clone https://github.com/fabiandickson82-code/NOVA-AI.git
cd NOVA-AI
python -m venv .venv
source .venv/bin/activate          # Windows: .venv\Scripts\activate

# 2. Install backend dependencies
pip install -r backend/requirements.txt

# 3. Configure provider (optional for live AI)
cp backend/.env.example backend/.env
# Edit backend/.env — for free local AI with Ollama:
#   NOVA_AI_BASE_URL=http://127.0.0.1:11434/v1
#   NOVA_AI_MODEL=llama3.2
#   NOVA_AI_API_KEY=

# 4. Start backend
cd backend
uvicorn app.main:app --reload --host 127.0.0.1 --port 8000

# 5. In another terminal, start frontend
python -m http.server 5173 --directory frontend
```

Open **http://127.0.0.1:5173**. API docs: http://127.0.0.1:8000/docs

See [backend/README.md](backend/README.md) and [frontend/README.md](frontend/README.md) for details.

## Product goals

- Reliable AI assistant via web interface (Android planned).
- Hybrid architecture: FastAPI backend, AI orchestrator, replaceable specialist providers.
- Private and secure user data with clear controls over memory and files.
- Incremental, tested development tracked in GitHub.

## Version 1.0 feature scope

1. AI Chat Assistant
2. Document Intelligence
3. Coding Assistant
4. Smart Memory
5. Admin Panel
6. Image Understanding
7. Voice Assistant
8. Web Research
9. Subscription System

## Development roadmap

Full 15-stage roadmap, deliverables and acceptance criteria: [ROADMAP.md](ROADMAP.md).

| Stage | Name | Status |
|---|---|---|
| 1 | Project Foundation | In progress (most docs + structure in place) |
| 2 | AI Engine | Scaffold started (OpenAI-compatible adapter) |
| 3 | Backend Development | Substantial progress (auth, conversations, docs, code, memory, research, subscriptions) |
| 4 | Frontend and UI | Working responsive UI connected to API |
| 5 | Document Intelligence | Implemented (TXT/MD/CSV/JSON/PDF/DOCX/XLSX) |
| 6 | Coding Assistant | Implemented (files + static check + AI assist) |
| 7 | Smart Memory | Implemented (user-controlled library) |
| 8 | Image Understanding | Scaffold present |
| 9 | Voice Assistant | Not started |
| 10 | Web Research | Implemented (SearXNG + AI synthesize) |
| 11 | Admin Panel | Scaffold present |
| 12 | Subscription and Business System | Scaffold present |
| 13 | Security, QA and Reliability | Partial (headers, login throttle, tests) |
| 14 | Deployment and Launch | Not started |
| 15 | Android App and Future Development | Not started |

## Mandatory development workflow

**PLAN → DESIGN → BUILD → INTEGRATE → TEST → GITHUB → APPROVAL**

A stage or feature is not complete merely because a screen or button exists. Completion requires working implementation, integration, passing tests, error handling, security checks, documentation, and a GitHub commit. Stage completion must be reviewed and approved before moving to the next stage.

## Current verified position

- Repository, roadmap, architecture proposal, UX direction and wireframes committed.
- FastAPI backend with health, auth (register/login/logout), conversations, chat, documents, code studio, memory, research, usage and subscription routes.
- Frontend connected to the backend API; conversations are persisted and scoped per user.
- SQLite used for local persistence; provider credentials stay server-side only.
- GitHub Actions runs backend tests + frontend JavaScript syntax check.
- Production hardening (shared rate limiting, HTTPS deployment, email verification, MFA, secure cookies, backups) remains outstanding.
- Do not mark a stage complete without evidence from implementation, tests and owner approval.

## Architecture direction

- Clients: Web UI first; Android client planned.
- Backend: FastAPI.
- AI Orchestrator: model/provider routing, context assembly, tool coordination.
- AI capabilities: chat, documents, coding, vision, voice, research.
- Data layer: relational database (SQLite for now), future vector search, file storage, user-controlled memory.

The first backend adapter uses an OpenAI-compatible API contract so the provider can be changed through server-side environment settings.

## Project principles

- Build within available budget; prefer free/open-source options where practical.
- Never expose API keys or secrets in source control.
- Use environment variables and documented example configuration.
- Keep features modular so AI providers can be replaced.
- Record decisions, tests, known limitations and progress in GitHub.

## Documentation

- [ROADMAP.md](ROADMAP.md) — full development stages
- [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) — system design
- [docs/PRODUCT_REQUIREMENTS.md](docs/PRODUCT_REQUIREMENTS.md) — product scope (draft)
- [docs/PHASE_1_CHECKLIST.md](docs/PHASE_1_CHECKLIST.md) — foundation checklist
- [backend/README.md](backend/README.md) — API and local run instructions
- [frontend/README.md](frontend/README.md) — UI run instructions
