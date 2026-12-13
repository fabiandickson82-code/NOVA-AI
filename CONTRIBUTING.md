# Contributing to NOVA AI

## Development workflow

Every feature or stage follows:

**PLAN → DESIGN → BUILD → INTEGRATE → TEST → GITHUB → APPROVAL**

Do not mark work complete until it is integrated, tested, documented, and committed.

## Branch strategy (current)

- `main` is the default branch and should always be runnable.
- Prefer small, focused commits with clear messages.
- For larger changes, create a feature branch (`feature/...` or `fix/...`) and open a pull request into `main`.
- Avoid force-pushing to `main`.

## Commit messages

Use short conventional prefixes where practical:

- `feat:` new capability
- `fix:` bug fix
- `docs:` documentation only
- `refactor:` code change that does not change behaviour
- `test:` tests only
- `chore:` tooling, ignore files, CI, etc.

Example: `fix(auth): reject expired sessions consistently`

## Secrets and configuration

- Never commit real API keys, passwords, or production `.env` files.
- Use `backend/.env.example` as the template.
- Keep provider credentials server-side only.

## Tests

Before requesting review:

```bash
cd backend
pip install -r requirements.txt
pytest -q
```

Frontend JavaScript syntax is also checked in CI (`node --check frontend/app.js`).

## Code style

- Prefer clear, readable Python with type hints on public functions.
- Keep frontend vanilla and dependency-free unless a framework is explicitly approved.
- Document known limitations in the relevant README.

## Pull requests

A good PR includes:

1. What changed and why.
2. How it was tested.
3. Any new environment variables or migration notes.
4. Confirmation that no secrets were added.

## Owner approval

Stage and major feature completion still requires explicit owner review as described in `ROADMAP.md` and `docs/PHASE_1_CHECKLIST.md`.
