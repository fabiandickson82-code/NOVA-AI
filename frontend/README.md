# NOVA AI Frontend

A dependency-free first web interface for the NOVA AI workspace.

## Run locally

From the repository root:

```bash
python -m http.server 8000 --directory frontend
```

Open `http://localhost:8000` in a browser.

## Current implementation

- Responsive dark-premium workspace shell.
- Navigation between Overview, Chat, Workbench, Documents, Code Studio, Research, Memory, and Settings.
- Local chat interaction preview.
- Mobile navigation drawer and reduced-motion support.

## Important limitations

- Chat is a local UI preview. It does not call an AI model or send messages to a server.
- Authentication, persistence, document upload, provider integration, voice, image understanding, and research are not implemented.
- Do not enter confidential information into this preview.
- External Google Fonts are optional; system fallback fonts are used if unavailable.

## Next integration milestone

Connect a server-side chat API and provider adapter. API keys must remain on the server and must never be placed in browser JavaScript.
