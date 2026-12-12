# NOVA AI

**Your Intelligent AI Assistant**  
Version: 1.0  
Architecture: Hybrid AI System  
Project status: Web UI, chat API, and SQLite conversation history committed — verification in progress

NOVA AI is a planned intelligent assistant with chat, document understanding, coding help, memory, image understanding, voice, web research, administration, and subscription capabilities.

## Product goals

- Provide a reliable AI assistant through a web interface, with an Android app planned.
- Use a hybrid architecture: a FastAPI backend, an AI orchestrator, and replaceable specialist AI providers.
- Keep user data private and secure, with clear controls over stored memory and files.
- Build incrementally, test every feature, and track all work in GitHub.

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

The complete 15-stage roadmap, deliverables, and acceptance criteria are maintained in [ROADMAP.md](ROADMAP.md).

| Stage | Name | Status |
|---|---|---|
| 1 | Project Foundation | In progress |
| 2 | AI Engine | Not started |
| 3 | Backend Development | Initial API scaffold started |
| 4 | Frontend and UI | Not started |
| 5 | Document Intelligence | Not started |
| 6 | Coding Assistant | Not started |
| 7 | Smart Memory | Not started |
| 8 | Image Understanding | Not started |
| 9 | Voice Assistant | Not started |
| 10 | Web Research | Not started |
| 11 | Admin Panel | Not started |
| 12 | Subscription and Business System | Not started |
| 13 | Security, QA and Reliability | Not started |
| 14 | Deployment and Launch | Not started |
| 15 | Android App and Future Development | Not started |

## Mandatory development workflow

**PLAN → DESIGN → BUILD → INTEGRATE → TEST → GITHUB → APPROVAL**

A stage or feature is not complete merely because a screen or button exists. Completion requires working implementation, integration, passing tests, error handling, appropriate security checks, documentation, and a GitHub commit. Stage completion must be reviewed and approved before moving to the next stage.

## Current verified position

- Repository created.
- Stage 1 — Project Foundation is in progress; no stage is yet verified complete.
- UX direction, initial wireframes, and architecture proposal are committed for owner review.\n- Responsive web UI and initial FastAPI chat/health endpoints are committed.\n- Frontend chat calls the backend API and supports saved conversations/history; live AI requires server-side provider configuration.\n- SQLite stores conversations and recent message context is sent with follow-up requests.\n- Account registration/login and per-user conversation isolation are implemented in the prototype; production hardening remains outstanding.\n- GitHub Actions run `49004472743` passed 13 backend tests and frontend JavaScript syntax validation.
- Do not mark a stage complete without evidence from implementation and tests.

## Architecture direction

- Clients: Web UI first; Android client planned.
- Backend: FastAPI.
- AI Orchestrator: model/provider routing, context assembly, and tool coordination.
- AI capabilities: chat, documents, coding, vision, voice, and research.
- Data layer: relational database, vector search, file storage, and user-controlled memory.

The first backend adapter uses an OpenAI-compatible API contract so the provider can be changed through server-side environment settings. Final stack and provider decisions remain subject to Stage 1 review.

## Project principles

- Build within the available budget; prefer free/open-source options where practical.
- Never expose API keys or secrets in source control.
- Use environment variables and documented example configuration.
- Keep features modular so AI providers can be replaced.
- Record decisions, tests, known limitations, and progress in GitHub.
