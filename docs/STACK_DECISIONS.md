# NOVA AI — Technology Stack Decisions

**Status:** Working decisions for the current prototype  
**Phase:** 1 — Project Foundation  
**Date recorded:** 2026-12-13  
**Note:** These reflect what is already implemented. Owner may still formally approve or change them.

## Summary

| Layer | Choice | Reason |
|---|---|---|
| Backend framework | FastAPI (Python 3.10+) | Fast, typed, excellent OpenAPI docs, async-friendly, low ceremony |
| AI provider interface | OpenAI-compatible HTTP API | Works with Ollama (free local), OpenAI, Groq, Together, many others without code changes |
| Database (prototype) | SQLite | Zero ops, file-based, sufficient for single-node development and early testing |
| Auth | Opaque bearer tokens + PBKDF2-HMAC-SHA256 password hashes | Simple, no JWT complexity yet; sessions stored hashed in DB |
| Frontend | Vanilla HTML / CSS / JS (no framework) | Zero build step, easy to host, full control, low dependency risk |
| Document parsing | pypdf, python-docx, openpyxl | Pure-Python, no system binaries required for basic extraction |
| Research | SearXNG (self-hosted / trusted instance) | Privacy-friendly, no paid search API required |
| Testing | pytest + GitHub Actions | Standard Python testing; CI already green |
| Packaging / deploy | Not chosen yet | Prefer simple platforms (Railway, Render, Fly.io, or VPS) when ready |

## Trade-offs

### FastAPI
- **Pros:** Speed of development, automatic docs, type hints, middleware ecosystem.
- **Cons:** Python GIL for CPU-heavy work; not ideal for pure high-concurrency CPU tasks without workers.

### SQLite
- **Pros:** No separate database server, easy backups (copy the file), perfect for early stages.
- **Cons:** Limited concurrent write throughput; will need Postgres (or similar) before multi-instance production.

### OpenAI-compatible adapter
- **Pros:** One code path supports local free models (Ollama) and commercial APIs.
- **Cons:** Feature differences between providers must be handled carefully; streaming and tool-calling need extra work later.

### Vanilla frontend
- **Pros:** No build tooling, no framework upgrade tax, small surface for supply-chain risk.
- **Cons:** Large single `app.js` will become harder to maintain; consider React/Vue/Svelte or modularization when complexity grows.

### Bearer tokens in sessionStorage
- **Pros:** Easy to implement and debug.
- **Cons:** XSS can steal tokens; production should move toward HttpOnly secure cookies + CSRF protection.

## What is deliberately deferred

- Separate vector database (until semantic memory needs it).
- Redis / shared rate limiter (until multi-worker deployment).
- Message queue / background workers (until long-running jobs become frequent).
- Kubernetes or heavy microservice split (not justified at current scale).
- Training or fine-tuning models (out of budget and scope for v1).

## Next decisions needed before production

1. Production database (Postgres recommended).
2. Hosting platform and region.
3. Session strategy (cookies vs tokens).
4. Primary commercial AI provider (if any) and cost limits.
5. Backup and retention policy.

## Acceptance

- [ ] Owner has reviewed these choices.
- [ ] Any required changes are recorded in a follow-up commit or issue.
