# NOVA AI Frontend

Dependency-free responsive web interface for the NOVA AI workspace.

## Run locally

**Recommended setup (backend + frontend together):**

1. Start the backend (from repository root):

```bash
python -m venv .venv
source .venv/bin/activate   # Windows: .venv\Scripts\activate
pip install -r backend/requirements.txt
cp backend/.env.example backend/.env
# Edit backend/.env and set NOVA_AI_* variables if you want live AI replies
cd backend
uvicorn app.main:app --reload --host 127.0.0.1 --port 8000
```

2. In a second terminal, serve the frontend:

```bash
python -m http.server 5173 --directory frontend
```

3. Open `http://127.0.0.1:5173` in your browser.

The frontend expects the API at `http://127.0.0.1:8000`. Adjust CORS origins in `backend/.env` (`NOVA_ALLOWED_ORIGINS`) if you change ports.

## Current implementation

- Responsive dark-premium workspace shell
- Navigation: Overview, Chat, Workbench, Documents, Code Studio, Research, Memory, Settings
- **Chat is connected to the backend** (`POST /api/v1/chat` and conversation endpoints)
- Account registration / login / logout via the auth API
- Conversation history is loaded from and saved to the backend (per-user isolation)
- Mobile navigation drawer and reduced-motion support

## Important limitations

- Live AI replies require server-side provider configuration (`NOVA_AI_BASE_URL`, `NOVA_AI_MODEL`, and optionally `NOVA_AI_API_KEY`). Without it the API returns HTTP 503.
- API keys and provider credentials must stay on the server — never put them in frontend JavaScript.
- Voice, image generation, and some advanced admin features still need further work.
- Production hardening (HTTPS, shared rate limiting, secure cookies, email verification, MFA) is not yet complete.
- Do not enter highly sensitive personal data into a development instance.

## Next milestones

- Streaming responses (SSE)
- Improved loading / empty / error states across all workspaces
- Stronger mobile polish and accessibility
- Connection to production deployment with proper CORS and HTTPS
