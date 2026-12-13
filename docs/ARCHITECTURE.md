# NOVA AI — System Architecture

**Status:** APPROVED by project owner  
**Phase:** 1 — Project Foundation  
**Version:** 0.1  
**Approved:** 2026-12-13  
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

Early development may run several logical modules inside one backend process (modular monolith) to keep hosting and maintenance costs low.

## 3. Main components and responsibilities

### 3.1 Client applications
- **Web client:** primary Version 1.0 interface; responsive Home, Chat, Workbench, Files, and Settings.
- **Android client:** future client using the same backend APIs and account model.
- Clients handle presentation, user input, and session interaction. They must not contain provider secrets or enforce security decisions on their own.

### 3.2 Backend API
- Framework: FastAPI (approved for current phase).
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

A provider can be replaced behind its adapter without changing client-facing API contracts.

### 3.6 Data services
- **Relational database:** users, roles, conversations, messages, task metadata, subscriptions, and audit events (SQLite for prototype; Postgres planned for production).
- **Private object storage:** uploaded documents and images when needed.
- **Vector index:** optional semantic retrieval for document chunks and user-approved memory.
- **Background queue:** asynchronous processing when required.

Prefer the fewest managed services possible for the first release.

## 4. Key data flows

### Chat request
1. Client sends a message to the authenticated API.
2. API validates input and checks conversation ownership and usage limits.
3. Conversation service stores the user message.
4. Orchestrator assembles permitted context and calls the selected chat adapter.
5. Assistant response is stored and returned to the client.
6. If generation fails, the API returns a clear error and does not show a false successful response.

### Document question
1. Client uploads through the authorized API.
2. Backend validates size, type, and limits.
3. File is stored privately and linked to its owner.
4. Content is extracted for supported formats.
5. Questions use only authorized content with bounded context.
6. Unsupported or failed files receive explicit status.

### Memory retrieval and deletion
1. Only permitted memory is considered.
2. Records are scoped to the authenticated user.
3. Users can inspect, correct, and delete entries.
4. Memory is not silently inferred from sensitive content.

### Research request
1. Orchestrator asks the approved search adapter for results.
2. Retrieved pages are treated as untrusted data, not instructions.
3. Source title, URL, and date are retained when available.
4. The model synthesizes an answer with evidence references.
5. Retrieval failures and weak evidence are disclosed.

## 5. Security and trust boundaries

- TLS/HTTPS for all production traffic.
- Secrets live only in server-side environment/secret storage; never in the client bundle or Git.
- Passwords use a modern password hashing algorithm; never reversible encryption.
- Server-side authorization checks every user-owned object and admin operation.
- Strict input validation, request size limits, rate limiting, and safe error messages.
- File uploads are private, type-checked, size-limited, and processed with resource limits.
- Retrieved documents and web pages are untrusted input and cannot override system instructions.
- Admin actions are role-protected and audited.
- Logs must avoid passwords, tokens, and unnecessary sensitive content.

## 6. Reliability and operations

- Explicit timeouts for external providers.
- Bounded retries only for retryable failures.
- Clear task states where asynchronous work exists.
- Health/readiness checks for deployed services.
- Structured logs without leaking private data.

## 7. Initial deployment shape

Modular monolith for the first release:
- One web client deployment.
- One FastAPI backend containing logical application modules.
- One relational database.
- External AI providers via server-side adapters.

Scale components separately only when measured need justifies it.

## 8. API groups

- `/api/v1/auth/*`
- `/api/v1/conversations/*`
- `/api/v1/chat/*`
- `/api/v1/documents/*`
- `/api/v1/memory/*`
- `/api/v1/code/*`
- `/api/v1/research/*`
- `/api/v1/subscriptions/*`
- `/api/v1/admin/*`
- `/api/v1/usage/*`
- `/api/v1/images/*`

Admin routes require explicit role authorization.

## 9. Architecture acceptance checklist

- [x] Owner approves component boundaries and modular-monolith starting approach.
- [x] Owner approves the main data flows and trust boundaries.
- [x] Technology choices are recorded in `docs/STACK_DECISIONS.md`.
- [x] Security, privacy, and failure behavior are reflected in implementation plans.
- [x] Cost and provider constraints are acknowledged (prefer free/local options first).

**Decision:** Approved by project owner on 2026-12-13.
