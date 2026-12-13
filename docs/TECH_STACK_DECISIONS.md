# NOVA AI — Technology Stack Decision Record

**Status:** Proposed implementation baseline; owner approval still required  
**Date:** 2026-12-13  
**Decision scope:** Version 1.0 web-first release

## Decision

Retain the technology already implemented in the repository for the first release. Avoid a rewrite while the product foundation is being completed.

| Layer | Current choice | Reason / constraint |
|---|---|---|
| Web client | Dependency-free HTML, CSS and JavaScript | Existing responsive UI; no build service or package installation required |
| API | Python 3.10+ with FastAPI | Existing async API, validation and automatic OpenAPI documentation |
| Model integration | Server-side OpenAI-compatible HTTP adapter | Provider can be changed without exposing keys in the browser |
| Initial persistence | SQLite | Lowest-cost local/prototype starting point |
| Production database | PostgreSQL migration target | Better concurrent writes, managed hosting and operational backups |
| File/document parsing | pypdf, python-docx, openpyxl | Already used by current document endpoints |
| Tests | pytest and Node syntax check | Already exercised by GitHub Actions |
| CI | GitHub Actions | Existing automated backend tests |
| Web hosting | Static frontend hosting; Vercel is an option | Keep frontend deployment separate from the Python API |
| API hosting | Python-compatible host | Must support persistent database and secure environment variables |

## Provider strategy

- Chat uses the configured OpenAI-compatible endpoint.
- Local Ollama is suitable for local development when the backend and Ollama run on the same host.
- Hosted providers must use HTTPS and server-side credentials.
- Vision, speech, and image generation must each have explicit capability adapters; a chat endpoint must not be represented as a vision or speech integration.
- Provider selection must consider price, rate limits, regional availability, data handling and model license before launch.

## Production constraints

SQLite is acceptable for local development and a small prototype only. Before a public multi-user launch, move to PostgreSQL or another supported managed relational database, add migrations, persistent private object storage, shared rate limiting, backups and restore tests.

The current frontend stores its bearer token in sessionStorage. This is a prototype choice, not the preferred production session design. Production should use secure, HttpOnly, SameSite cookies and CSRF protection where applicable.

## Decisions still requiring owner approval

1. Final frontend framework (retain vanilla JS for V1 or migrate later).
2. Production database and hosting vendor/region.
3. AI, vision, speech and image provider selection and spending limits.
4. Payment provider and supported markets.
5. Domain, privacy policy, retention policy and backup objectives.

No paid provider, hosting account, domain or payment gateway is assumed to have been purchased.
