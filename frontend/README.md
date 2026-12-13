# NOVA AI Frontend

A dependency-free responsive web client for the NOVA AI workspace.

## Run locally

From repository root:
```bash
python -m http.server 5173 --directory frontend
```

Open http://localhost:5173. Start the FastAPI backend separately as described in [the project setup guide](../docs/SETUP.md).

## Current implementation

- Dark Premium workspace shell with violet and cyan accents.
- Responsive navigation and mobile drawer.
- Account registration and login flows connected to the backend.
- Chat and saved conversation integration.
- Documents, Code Studio, Research, Memory, Image Studio, Settings and Admin Center screens.
- API requests use a configurable API base and bearer session token.
- Provider credentials remain on the backend.

## Important limitations

A screen or API route does not by itself prove that a capability is production-ready. Live chat, image generation, document analysis and research require their respective provider configuration. Speech input/output and full image understanding are not yet verified end-to-end. Some administrative, billing and subscription workflows still need complete UI integration and production-grade payment verification.

The frontend currently stores the bearer token in sessionStorage. Treat this as a prototype session approach; production should move to secure HttpOnly cookies with appropriate CSRF protection.

Never place API keys or other provider secrets in browser JavaScript.
