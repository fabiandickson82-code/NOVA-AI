# NOVA AI — Git and Contribution Workflow

## Branches

- `main`: stable integration branch.
- `feat/<short-description>`: feature work.
- `fix/<short-description>`: bug fixes.
- `docs/<short-description>`: documentation-only work.

Do not force-push shared branches or commit secrets.

## Required change sequence

1. PLAN — define scope, acceptance criteria and risks.
2. DESIGN — identify affected UI, API, data and provider contracts.
3. BUILD — implement a small reviewable change.
4. INTEGRATE — connect it to existing routes and frontend flows.
5. TEST — add/update automated tests and run relevant checks.
6. GITHUB — commit to a feature branch and open a pull request.
7. APPROVAL — review CI and obtain owner approval before merging.

## Definition of Done

A feature is not DONE merely because a route, screen, or design exists. Require:
- Working end-to-end behavior.
- Server-side authentication and ownership checks where user data is involved.
- Input validation and safe failure behavior.
- Automated tests for success, invalid input, authorization and provider failure as applicable.
- Documentation and configuration examples.
- Passing CI evidence.
- Owner acceptance for product/design decisions.

## Current repository baseline

- Default branch: `main`.
- Current API framework: FastAPI.
- Frontend: static HTML/CSS/JavaScript.
- Backend tests: pytest.
- CI: GitHub Actions workflow `.github/workflows/backend-ci.yml`.

Branch protection, required reviewers and repository-level security settings have not been verified in this record. Confirm them in GitHub repository settings before treating governance controls as complete.
