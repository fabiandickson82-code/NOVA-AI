# NOVA AI — System Architecture

**Status:** Architecture proposal for owner review  
**Phase:** 1 — Project Foundation  
**Version:** 0.1  
**Principle:** Modular hybrid architecture; provider-independent interfaces; secure-by-default boundaries.

## 1. Architecture goals

- Deliver one coherent assistant across chat, documents, coding, vision, voice, and research.
- Keep the web client separate from backend business logic.
- Route model calls through a replaceable AI orchestration layer.
- Keep user data isolated and under user control.
- Start with a low-cost deployment shape and allow components to scale independently later.
- Make failures observable and recoverable; never report an operation as successful when it failed.

## 2. High-level system map

```mermaid
flowchart TB
    U[User] --> W[Web Client]
    U -. future .-> A[Android Client]
    W --> API[Backend API]
    A -. future .-> API

    API --> AUTH[Authentication and Authorization]
    API --> APP[Application Services]
    APP --> CHAT[Conversation Service]
    APP --> FILES[File and Document Service]
    APP --> MEMORY[Memory Service]
    APP --> TASKS[Task and Job Service]
    APP --> BILLING[Subscription and Entitlement Service]

    CHAT --> ORCH[AI Orchestrator]
    FILES --> ORCH
    MEMORY --> ORCH
    TASKS --> ORCH
    ORCH --> ADAPTERS[Provider Adapters]
    ADAPTERS --> LLM[Chat Model Provider]
    ADAPTERS --> VISION[Vision Provider]
    ADAPTERS --> SPEECH[Speech Providers]
    ADAPTERS --> SEARCH[Web Search Provider]

    APP --> DB[(Relational Database)]
    FILES --> OBJECTS[(Private File Storage)]
    MEMORY --> VSTORE[(Vector Search Index)]
    TASKS --> QUEUE[(Background Job Queue)]

    API --> OBS[Logs, Metrics and Error Monitoring]
    ORCH --> OBS
```

The diagram is a logical design. It does not mean these services have already been implemented or deployed. Early development may run several logical modules inside one backend process to keep hosting and maintenance costs low.

## 3. Main components and responsibilities

### 3.1 Client applications
- **Web client:** primary Version 1.0 interface; responsive Home, Chat, Workbench, Files, and Settings.
- **Android client:** future client using the same backend APIs and account model.
- Clients handle presentation, user input, and session interaction. They must not contain provider secrets or enforce security decisions on their own.

### 3.2 Backend API
- Proposed framework direction: FastAPI, subject to final stack approval.
- Exposes versioned API endpoints to clients.
- Validates requests and responses.
- Enforces authentication, authorization, ownership, quotas, and rate limits.
- Coordinates application services and returns consistent error formats.
- Never trusts client-supplied user IDs or entitlement claims.

### 3.3 Application services
- **Identity service:** users, sessions, authentication, roles, and permissions.
- **Conversation service:** conversations, messages, titles, and history.
- **Document service:** upload validation, metadata, processing status, and extraction requests.
- **Memory service:** consented memory records, retrieval, review, correction, and deletion.
- **Task service:** long-running work, progress, retries, and failure states.
- **Entitlement service:** plan limits and permissions, enforced server-side.
- These are logical modules initially, not necessarily separate microservices.

### 3.4 AI Orchestrator
The orchestrator is the controlled entry point for model-backed work:
1. Receives a validated task from an application service.
2. Checks user permissions, plan limits, and task constraints.
3. Builds the minimum required context.
4. Selects a provider adapter based on capability and configuration.
5. Calls the provider with timeouts and bounded retries.
6. Validates and normalizes the result.
7. Records usage and relevant task status.
8. Returns a structured result or a safe error.

The orchestrator must not bypass application authorization or expose provider credentials to clients.

### 3.5 Provider adapters
Define stable internal interfaces for:
- Text/chat generation.
- Vision and image question answering.
- Speech-to-text and text-to-speech.
- Web search and page retrieval.
- Embeddings, when semantic retrieval is enabled.

A provider can be replaced behind its adapter without changing client-facing API contracts. Provider choice, licenses, cost, and availability remain separate decisions.

### 3.6 Data services
- **Relational database:** users, roles, conversations, messages, task metadata, subscriptions, and audit events.
- **Private object storage:** uploaded documents and images; access must be authorized and time-limited where signed links are used.
- **Vector index:** optional semantic retrieval for document chunks and user-approved memory. It must retain ownership metadata and support deletion.
- **Background queue:** asynchronous document processing and other tasks that should not block an HTTP request.

For the first working release, prefer the fewest managed services possible. Do not introduce a separate vector database or queue until the chosen implementation needs it.

## 4. Key data flows

### Chat request
1. Client sends a message to the authenticated API.
2. API validates input and checks conversation ownership and usage limits.
3. Conversation service stores the user message.
4. Orchestrator assembles permitted context and calls the selected chat adapter.
5. Assistant response is stored and returned to the client.
6. If generation fails, the API returns a clear error and the conversation does not show a false successful response.

### Document question
1. Client requests an upload destination or uploads through the authorized API.
2. Backend validates size, extension, actual file type, and processing limits.
3. File is stored privately and linked to its owner.
4. A background task extracts supported content.
5. Document question retrieves only authorized chunks and sends bounded context to the model.
6. Answer includes source/page references where extraction supports them.
7. Unsupported, encrypted, oversized, or failed files receive explicit status and explanation.

### Memory retrieval and deletion
1. Only permitted memory is considered for a request.
2. Memory records are scoped to the authenticated user and have provenance/consent metadata.
3. Users can inspect and correct stored entries.
4. Deletion removes the source record and associated derived/indexed entries according to the retention policy.
5. Memory is not silently inferred from sensitive content.

### Research request
1. Orchestrator asks the approved search adapter for results.
2. Retrieved pages are treated as untrusted data, not instructions.
3. Source title, URL, and date are retained when available.
4. The model synthesizes an answer with evidence references.
5. Retrieval failures and weak evidence are disclosed.

## 5. Security and trust boundaries

- TLS/HTTPS for all production traffic.
- Secrets live only in server-side environment/secret storage; never in the client bundle or Git.
- Passwords, if locally managed, use a modern password hashing algorithm; never reversible encryption.
- Server-side authorization checks every user-owned object and admin operation.
- Strict input validation, request size limits, rate limiting, and safe error messages.
- File uploads are private, type-checked, size-limited, and processed with resource limits.
- External model/search providers receive only the minimum necessary data; provider data handling must be reviewed before selection.
- Retrieved documents and web pages are untrusted input and cannot override system or developer instructions.
- Admin actions are role-protected and audited.
- Logs must avoid passwords, tokens, raw secrets, and unnecessary sensitive user content.
- Backups, retention, account deletion, and data export behavior must be defined before production.

## 6. Reliability and operations

- Explicit connection and response timeouts for external providers.
- Bounded retries with backoff only for retryable failures.
- Idempotency for operations that may be retried, especially uploads, billing callbacks, and background jobs.
- Clear task states: queued, processing, completed, failed, and cancelled where supported.
- Health/readiness checks for deployed services.
- Structured logs and error identifiers that help diagnose failures without leaking private data.
- Database migrations are versioned and tested.
- Background jobs have retry limits and a visible terminal failure state.

## 7. Initial deployment shape

For a low-budget first release, prefer a modular monolith:
- One web client deployment.
- One FastAPI backend deployment containing the logical application modules.
- One relational database.
- Private file storage only when document/image upload is implemented.
- A simple background worker/queue only when asynchronous processing is introduced.
- External AI providers accessed through server-side adapters.

Scale components separately only when measured load, reliability, or provider constraints justify it. Do not start with Kubernetes or a large microservice fleet without a demonstrated need.

## 8. API and module boundaries

Proposed API groups (exact routes are finalized during backend design):
- `/api/v1/auth/*`
- `/api/v1/users/*`
- `/api/v1/conversations/*`
- `/api/v1/chat/*`
- `/api/v1/files/*`
- `/api/v1/documents/*`
- `/api/v1/memory/*`
- `/api/v1/tasks/*`
- `/api/v1/research/*`
- `/api/v1/subscriptions/*`
- `/api/v1/admin/*`

All routes are proposals, not implemented endpoints. Admin routes require explicit role authorization. Public API contracts must not expose provider-specific implementation details.

## 9. Decisions still open

These require explicit review and must not be silently treated as final:
- Frontend framework and hosting.
- Final backend framework/version and runtime.
- Database engine and hosting.
- Authentication/session strategy.
- File/object storage provider.
- Background worker/queue choice.
- AI, vision, speech, embedding, and search providers.
- Vector retrieval implementation and whether it is needed in the first release.
- Deployment platform, region, budget, and backup policy.
- Exact data retention and privacy policy.

## 10. Architecture acceptance checklist

- [ ] Owner approves component boundaries and modular-monolith starting approach.
- [ ] Owner approves the main data flows and trust boundaries.
- [ ] Technology choices are recorded in a separate decision record.
- [ ] API contracts and data model are designed before implementation.
- [ ] Security, privacy, and failure behavior are reflected in implementation plans.
- [ ] Cost and provider constraints are reviewed before selecting external services.

**Current status:** Architecture proposal documented for review. No runtime components or APIs have been implemented by this document.
