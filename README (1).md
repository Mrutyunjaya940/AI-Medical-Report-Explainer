# AI-Medical-Report-Explainer

## MediExplain: architecture blueprint

> **Status:** This is a proposed architecture, not a claim that the features are implemented or clinically validated.

MediExplain is intended to help adults understand printed laboratory reports. A user uploads a report, reviews and confirms extracted results, and receives plain-language educational explanations, sources and questions for a clinician. It is not a substitute for professional medical advice.

### Initial scope

- English complete blood count (CBC) reports first; Hindi follows bilingual review.
- Glucose, lipid and thyroid reports may follow validation of the first workflow.
- Family profiles, medication guidance, payments, open-ended chat and hospital integration are outside the initial release.

## System architecture

```mermaid
flowchart TB
    subgraph CLIENTS["Client applications"]
        WEB["React + TypeScript website"]
        MOBILE["React Native + Expo app"]
    end
    subgraph ENTRY["Public entry"]
        PROXY["HTTPS reverse proxy"]
        IDP["OIDC identity provider"]
    end
    subgraph BACKEND["Spring Boot backend"]
        API["API role: authorization and workflow"]
        WORKER["Worker role: extraction and explanation"]
        RULES["Java rules and source retrieval"]
        VALIDATE["Output validation"]
    end
    subgraph PROCESSING["Document and model processing"]
        PDF["PDFBox"]
        OCR["Tesseract OCR"]
        MODEL["Private Ollama service"]
    end
    subgraph DATA["Private data services"]
        DB[("PostgreSQL: records and jobs")]
        STORE[("Private object storage: reports and exports")]
    end
    WEB <-->|HTTPS requests and responses| PROXY
    MOBILE <-->|HTTPS requests and responses| PROXY
    WEB <-->|Login| IDP
    MOBILE <-->|Login with PKCE| IDP
    PROXY <--> API
    API -.->|Validate identity and tokens| IDP
    API -->|Read and write records and jobs| DB
    API -->|Store and retrieve files| STORE
    DB -->|Claim queued job| WORKER
    WORKER -->|Read report| STORE
    WORKER --> PDF
    WORKER --> OCR
    WORKER -->|Save extracted observations| DB
    API -->|Save user-confirmed revision| DB
    DB -->|Confirmed explanation job| WORKER
    WORKER --> RULES
    RULES -->|Retrieve approved passages| DB
    RULES -->|Confirmed results and passages| MODEL
    MODEL --> VALIDATE
    VALIDATE -->|Save validated output| DB
```

The API and worker are separate deployable roles from one modular backend codebase. PostgreSQL, object storage administration and Ollama remain private; clients do not access the model directly. The API returns only validated explanations.

### Technology responsibilities

| Component | Responsibility |
| --- | --- |
| React, TypeScript and Vite | Web upload, review, explanations, history and account controls |
| React Native and Expo | Mobile workflow, camera and document selection |
| HTTPS reverse proxy | Request routing and transport security |
| Spring Boot API | Authorization, business operations and job creation |
| Spring Boot worker | Extraction, validation, generation and export |
| PostgreSQL | Structured records, revisions and persistent jobs |
| Private object storage | Original reports, rendered pages and summary files |
| PDFBox and Tesseract | Digital PDF extraction, page rendering and OCR |
| Ollama | Private local model inference |
| OIDC identity provider | Login, credential management and recovery |

Use Java 21, a compatible stable Spring Boot release, Spring Security, Spring Data JPA and Flyway. Generate shared TypeScript API types from OpenAPI. Keep infrastructure behind interfaces such as `ObjectStorage`, `DocumentExtractor` and `ExplanationModelClient`.

### Backend modules

`identity`, `consent`, `report`, `extraction`, `observation`, `validation`, `knowledge`, `explanation`, `processing`, `export`, `audit` and `feedback`. Controllers validate requests; services enforce ownership and workflow rules; repositories persist data.

## End-to-end processing

1. Authenticate the user and record applicable consent.
2. Check the file signature, size, page count and supported format.
3. Store the original privately; create the report, first revision, file metadata and extraction job. Clean up an uploaded orphan if the database transaction fails.
4. A worker claims the job with a lease, then extracts page text and uses OCR where usable PDF text is unavailable.
5. Extract observations, preserving raw values, units, reference ranges and source locations; flag uncertainty.
6. Show the report alongside an editable result table. The user reviews and confirms a revision.
7. Create an explanation job tied to that confirmed revision and requested language.
8. Compare results with applicable printed ranges in Java; keep unresolved cases explicit.
9. Retrieve approved educational passages and generate structured output.
10. Validate structure, numbers and citation identifiers, and evaluate claim support separately. Return only validated output.
11. Editing a confirmed report creates a new revision and removes older explanations from the current display.

## Upload-to-explanation sequence

```mermaid
sequenceDiagram
    actor User
    participant Client as Web or mobile client
    participant API as Spring Boot API
    participant DB as PostgreSQL
    participant Store as Private storage
    participant Worker as Spring Boot worker
    participant Tools as PDFBox / Tesseract
    participant Model as Private Ollama

    User->>Client: Upload CBC report
    Client->>API: Submit report and consent
    API->>API: Check identity, file and consent
    API->>Store: Store original report
    API->>DB: Create report, revision and extraction job
    API-->>Client: 202 Accepted
    Worker->>DB: Claim extraction job
    Worker->>Store: Retrieve report
    Worker->>Tools: Extract text and run OCR if needed
    Tools-->>Worker: Extracted text
    Worker->>DB: Save observations and uncertainty flags
    Client->>API: Request extracted results
    API-->>Client: Results and source locations
    User->>Client: Review and correct results
    Client->>API: Confirm current revision
    API->>DB: Freeze confirmed revision
    Client->>API: Request explanation
    API->>DB: Create explanation job
    API-->>Client: 202 Accepted
    Worker->>DB: Claim job and retrieve confirmed results
    Worker->>DB: Retrieve approved educational passages
    Worker->>Worker: Compare values with printed ranges
    Worker->>Model: Generate structured explanation
    Model-->>Worker: Proposed output
    Worker->>Worker: Validate structure, values and citations
    Worker->>DB: Save validated explanation
    Client->>API: Request latest explanation
    API-->>Client: Validated explanation for current revision
```

## Workflow and concurrency

```mermaid
stateDiagram-v2
    [*] --> UPLOADED
    UPLOADED --> EXTRACTING
    EXTRACTING --> REVIEW_REQUIRED
    REVIEW_REQUIRED --> CONFIRMED
    CONFIRMED --> EXPLAINING
    EXPLAINING --> READY
    READY --> REVIEW_REQUIRED: Create edited revision
    EXTRACTING --> FAILED
    EXPLAINING --> FAILED
    FAILED --> EXTRACTING: Retry extraction
    FAILED --> EXPLAINING: Retry confirmed explanation
    READY --> DELETING
    DELETING --> [*]
```

Deletion is permitted from every active state; only one deletion edge is shown for readability. After deletion, the report row is absent and the deletion request records completion.

- Use `reports.lock_version` for optimistic locking and reject stale updates.
- Create the report and first revision in the same transaction; enforce immutability of confirmed revisions and observations in application services.
- Create explanation jobs only for confirmed revisions and bind each job to its exact explanation and revision.
- Claim queued jobs using `SELECT FOR UPDATE SKIP LOCKED` in a short transaction; renew leases during long work.
- Before committing completion, verify the lease, current revision and deletion status in one transaction. A worker that loses its lease must not commit results.
- Make completion and retries idempotent; use bounded retries with backoff and store error codes without patient text.

## Database relationships

```mermaid
erDiagram
    APP_USERS ||--o{ REPORTS : owns
    APP_USERS ||--o{ CONSENT_EVENTS : records
    APP_USERS ||--o{ FEEDBACK : submits
    APP_USERS ||--o{ IDEMPOTENCY_REQUESTS : retries
    REPORTS ||--o{ REPORT_FILES : stores
    REPORTS ||--o{ REPORT_PAGES : contains
    REPORTS ||--|{ REPORT_REVISIONS : versions
    REPORTS ||--o{ PROCESSING_JOBS : processes
    REPORTS ||--o{ FEEDBACK : receives
    REPORT_REVISIONS ||--o{ OBSERVATIONS : contains
    REPORT_PAGES o|--o{ OBSERVATIONS : locates
    TEST_CATALOG o|--o{ OBSERVATIONS : identifies
    REPORT_REVISIONS ||--o{ EXPLANATIONS : explains
    EXPLANATIONS ||--o{ EXPLANATION_SOURCES : cites
    KNOWLEDGE_DOCUMENTS ||--o{ KNOWLEDGE_PASSAGES : contains
    KNOWLEDGE_PASSAGES ||--o{ EXPLANATION_SOURCES : supports
    KNOWLEDGE_PASSAGES ||--o{ PASSAGE_TESTS : maps
    TEST_CATALOG ||--o{ PASSAGE_TESTS : maps
    DELETION_REQUESTS ||--o{ DELETION_OBJECTS : tracks
```

| Tables | Purpose |
| --- | --- |
| `app_users`, `consent_events` | Identity-provider-linked accounts and append-only consent events |
| `reports`, `report_files`, `report_pages`, `report_revisions` | Report ownership, stored files, page extraction and confirmed revisions |
| `test_catalog`, `observations` | Test identifiers and raw, parsed, reviewed results with source evidence |
| `knowledge_documents`, `knowledge_passages`, `passage_tests` | Versioned approved sources and test-to-passage mapping |
| `explanations`, `explanation_sources` | Revision-bound output and exact cited passages |
| `processing_jobs` | Durable queue, deduplication, leases and retries |
| `feedback`, `idempotency_requests` | User feedback and safe request retries |
| `audit_events`, `deletion_requests`, `deletion_objects` | Minimal audit history and deletion progress |

Generate UUIDs in Java; use PostgreSQL `numeric` for numeric values and `timestamptz` for timestamps. Preserve raw text such as `<5` and `Negative`. Maintain `updated_at` in application services. Audit and deletion records use pseudonymous identifiers without foreign keys to live accounts or reports; define their retention policy. SQL constraints alone do not provide tenant isolation.

## Model and knowledge contract

The model receives confirmed observations, deterministic comparison results, approved educational passages, the requested language and a response schema. Avoid identifying metadata unless needed for the declared feature. The response contains an overview, per-test explanations, consultation questions, citations and limitations.

The server checks numbers, response structure and source identifiers. Citation existence alone does not establish that a claim is supported; evaluate support separately. Rejected output must not be shown as validated, and generation failures should use a limited fallback. Once cited, source versions and passages remain immutable; retire outdated material from retrieval without breaking old citations.

Start with exact test-to-passage lookup. Vector search, embeddings, conversations and fine-tuning are outside the initial design. Evaluate unsupported claims, numerical corruption, instruction injection and language accuracy.

## API outline

All report operations require ownership checks. Return consistent error codes, a request ID and field-level validation errors; do not return report text in stack traces. Fingerprint idempotent requests and reject key reuse with a different payload.

| Method | Route | Purpose |
| --- | --- | --- |
| GET | `/api/v1/me` | Current user |
| PATCH | `/api/v1/me/preferences` | Language preference |
| POST | `/api/v1/consents` | Record consent event |
| POST | `/api/v1/reports` | Upload and queue extraction; return 202 |
| GET | `/api/v1/reports` | Paginated history |
| GET | `/api/v1/reports/{id}` | Status and metadata |
| GET | `/api/v1/reports/{id}/document` | Authorized document access |
| GET | `/api/v1/reports/{id}/observations` | Current observations |
| PATCH | `/api/v1/reports/{id}/observations` | Version-checked correction |
| POST | `/api/v1/reports/{id}/confirm` | Confirm current revision |
| POST | `/api/v1/reports/{id}/explanations` | Queue generation; return 202 |
| GET | `/api/v1/reports/{id}/explanations/latest` | Latest validated explanation for the current revision and requested language |
| POST | `/api/v1/reports/{id}/exports` | Queue summary generation |
| GET | `/api/v1/reports/{id}/summary` | Download completed summary |
| POST | `/api/v1/reports/{id}/feedback` | Submit an issue |
| DELETE | `/api/v1/reports/{id}` | Start deletion; return 202 and request ID |
| GET | `/api/v1/deletion-requests/{id}` | Authorized deletion status |
| DELETE | `/api/v1/me` | Start account deletion |

## Security, privacy and operations

- Use a secure HTTP-only web session with CSRF protection. On mobile, use OIDC authorization code flow with PKCE and platform secure storage. Validate token issuer, audience and expiry.
- Use separate staging and production credentials, databases and storage; keep secrets out of source control and use runtime database roles distinct from the Flyway migration role.
- Use Docker Compose locally and synthetic data in development. Test encrypted backups and restoration.
- Monitor queue age, failures, latency, inference saturation and storage growth without logging report contents.
- For deletion, lock and mark the report `DELETING`, block new processing, cancel jobs and persist object keys. Delete objects idempotently, remove report data transactionally and complete the deletion request. Account deletion also coordinates identity-provider deletion and applicable retention obligations.
- Document backup expiry and how deletion is handled after restoration.

## Verification and milestones

Before adopting a schema, run migrations against a fresh PostgreSQL test database. Test report/revision creation, cross-report source-page rejection, job-to-explanation consistency, deletion cascades, orphan cleanup and duplicate job rejection. Add integration tests for ownership, confirmed-revision immutability, consent, lease loss and concurrent deletion. No schema execution or validation is asserted by this README.

| Weeks | Planned deliverable |
| --- | --- |
| 1–3 | Scope, user research, synthetic reports and model benchmark |
| 4 | Repository, Spring Boot, React, PostgreSQL, migrations and CI |
| 5–6 | Identity, ownership checks, uploads and deletion |
| 7–9 | PDF extraction, OCR, observation review and revision management |
| 10 | Deterministic range comparisons and ambiguity handling |
| 11–13 | Reviewed knowledge, generation, validation and evaluation |
| 14–15 | Complete web flow and summary export |
| 16–18 | Mobile implementation and interrupted-network testing |
| 19 | Hindi interface and bilingual review |
| 20–21 | Held-out accuracy, access-control, race-condition and usability testing |
| 22–24 | Deployment, restore testing and controlled beta |

The estimate assumes 15–20 hours per week. Public launch requires the relevant clinical, privacy and regulatory assessment for the actual intended use. Local model software still requires inference hardware and operational resources.
