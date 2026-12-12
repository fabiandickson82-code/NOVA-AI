# NOVA AI — Phase 1 Project Foundation Checklist

**Status:** IN PROGRESS  
**Rule:** Mark an item DONE only after its evidence is present in GitHub and verified. A document describing future work is not proof that implementation or testing is complete.

## Work completed and verified

| Item | Status | Evidence |
|---|---|---|
| Product name, purpose, and initial Version 1.0 feature scope | DONE | `README.md`, `ROADMAP.md` |
| 15-stage development roadmap and Definition of Done | DONE | `ROADMAP.md` |
| Initial UX/UI direction | DONE | `docs/UX_UI_DIRECTION.md` |
| First low-fidelity Home, Chat, and Workbench wireframes | DONE — owner review pending | `docs/UX_UI_WIREFRAMES.md` |

## Remaining Phase 1 work

| # | Required item | Status | What will count as completion |
|---|---|---|---|
| 1 | Confirm requirements, target users, goals, and Version 1.0 scope | DRAFT CREATED — OWNER REVIEW REQUIRED | `docs/PRODUCT_REQUIREMENTS.md` committed; owner approval still outstanding |
| 2 | Approve wireframes and core navigation flows | PENDING OWNER REVIEW | Owner approval recorded; revisions documented if requested |
| 3 | Define system architecture and component boundaries | DRAFT — OWNER REVIEW | Architecture document showing frontend, backend, database, AI provider adapters, integrations, trust boundaries, and data flow |
| 4 | Select technology stack and document trade-offs | NOT STARTED | Decision record for frontend, backend, database, deployment approach, test tooling, and reasons for choices |
| 5 | Confirm repository settings, branch strategy, and Git workflow | NOT STARTED | Default branch/protection and contribution workflow checked and documented |
| 6 | Design project folder structure | NOT STARTED | Approved directory tree aligned with the architecture |
| 7 | Create architecture notes and setup guide | PARTIAL | Architecture proposal committed; setup guide remains outstanding |
| 8 | Define local development environment and configuration | NOT STARTED | Reproducible setup instructions, supported runtime versions, and configuration contract |
| 9 | Add `.gitignore`, safe environment examples, and secret-handling rules | NOT STARTED | Ignore rules and `.env.example` committed; no real credentials included |
| 10 | Establish formatting, linting, and test conventions | NOT STARTED | Tool configuration, sample test, and documented commands |
| 11 | Run baseline checks | NOT STARTED | Install/setup, format/lint, and test commands run with recorded PASS results |
| 12 | Verify no credentials or secrets are committed | NOT STARTED | Repository scan/check completed; findings resolved or documented |

## Phase 1 exit criteria

- [ ] Requirements and Version 1.0 scope are approved.
- [ ] Wireframes and primary navigation flows are approved.
- [ ] Architecture and component boundaries are documented.
- [ ] Technology stack decisions and trade-offs are documented.
- [ ] Repository settings and Git workflow are confirmed.
- [ ] Project folder structure is created.
- [ ] README, roadmap, architecture notes, and setup guide are usable.
- [ ] Local development configuration is reproducible.
- [ ] `.gitignore`, safe environment example, and secret rules are in place.
- [ ] Formatting, linting, and test conventions are configured.
- [ ] Baseline checks pass.
- [ ] No credentials or secrets are committed.
- [ ] GitHub evidence is verified and the owner approves Phase 1 closure.

## Working sequence

1. Review and approve `docs/PRODUCT_REQUIREMENTS.md` and the wireframes.
2. Review and approve the architecture and component boundaries.
3. Choose the stack with cost and free-tier constraints in mind.
4. Confirm repository workflow and create the project structure.
5. Add environment/security conventions and quality checks.
6. Run baseline verification and request Phase 1 approval.

**Current gate:** Do not start Phase 2 AI Engine or claim Phase 1 complete until every exit criterion above has evidence and owner approval.
