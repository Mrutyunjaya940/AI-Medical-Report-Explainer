# MediExplain backend for local development

Use synthetic data only. The initial parser covers a small set of English CBC row layouts. A successful extraction can omit rows. Review the original before confirming. This build has no clinically reviewed dataset and has not been approved for patient use.

## Start in IntelliJ

1. Open the Maven project and reload dependencies. Use Java 21 or later. Start PostgreSQL and your existing mediexplain database. Keep the database password in the ignored local configuration. Spring validates the existing schema. Do not rerun database/schema.sql on this database.
2. In Run > Edit Configurations, select MediExplainBApplication. Set the environment variables below for this run only. Keep the run configuration private.
3. Start the app and check GET http://localhost:8080/api/v1/actuator/health. Use http://localhost:5173 for React or set MEDIEXPLAIN_FRONTEND to its exact origin.
4. To run the tests in PowerShell from the project root, use `.\mvnw.cmd test`. Keep the worker disabled for tests. Use a disposable PostgreSQL database initialized with database/schema.sql for isolated testing.

| Environment variable | Value |
|---|---|
| SPRING_PROFILES_ACTIVE | local |
| MEDIEXPLAIN_LOCAL_PASSWORD | A unique development-only password of at least 16 characters, up to 72 UTF-8 bytes |
| MEDIEXPLAIN_WORKER_ENABLED | true only on a development database where you want queued work and requested deletions to run |
| MEDIEXPLAIN_STORAGE | Optional private directory outside Git. Defaults to .mediexplain/reports under the user's home directory |
| MEDIEXPLAIN_TESSERACT | Optional absolute path to the Tesseract executable with English data. Defaults to tesseract on PATH |
| MEDIEXPLAIN_MODEL | Exact local Ollama model name with tag |
| MEDIEXPLAIN_MODEL_DIGEST | Exact digest of that installed model from the local Ollama /api/tags endpoint |

The local profile binds to 127.0.0.1. The developer login requires both the profile and password. Omit both outside development. No Google client is required for local testing. Each user must have an individual identity before handling real reports. Use a single dedicated, empty database for local testing. Only one account named developer is shared by the local login.

## Session and requests

All paths below follow /api/v1. Send credentials: "include" on every React fetch. Keep the CSRF token in memory.

1. GET /csrf. Keep the session cookie and read token and headerName from the JSON response.
2. POST /local/login with Content-Type application/x-www-form-urlencoded, username=developer and your password as form parameters. Send the token in X-CSRF-TOKEN. A successful response returns 204. Never embed the password in React, URLs, source code or Git.
3. GET /csrf again after login. Use the fresh header on every POST, PATCH and DELETE. GET /me returns the authenticated profile. PATCH /me/preferences accepts {"preferredLanguage":"en"} using en, hi or or.
4. After presenting the applicable notice and receiving an explicit user choice, POST /consents with {"purpose":"REPORT_PROCESSING","noticeVersion":"v1","action":"GRANTED"}. Send WITHDRAWN to revoke it. Withdrawal blocks new processing and prevents publication by in-flight jobs. It does not delete stored data.
5. POST /reports as multipart form data with field file and an optional unique Idempotency-Key header. Reuse the same key when retrying the same upload within 24 hours. PDF, JPEG and PNG uploads are limited to 10 MiB, 10 PDF pages and 16 million pixels per rendered page. The response returns 202 with reportId. GET /reports?page=0&size=20 lists reports.
6. Poll GET /reports/{id} with backoff until REVIEW_REQUIRED or FAILED. GET /reports/{id}/document downloads the original. GET /reports/{id}/observations returns pages, observations, revisionNumber and lockVersion.
7. PATCH /reports/{id}/observations with the current version and corrections. Example shape follows. Replace the sample ID, versions and fields with values verified against the original.

```json
{
  "revisionNumber": 1,
  "lockVersion": 2,
  "corrections": [{
    "observationId": "00000000-0000-0000-0000-000000000000",
    "originalTestName": "Hemoglobin",
    "rawValue": "13",
    "rawUnit": "g/dL",
    "rawReferenceRange": "12-16",
    "reviewed": true
  }]
}
```

8. POST /reports/{id}/confirm with revisionNumber and the **latest** lockVersion after checking every row. On 409 reload the report and reconcile changes. Confirmed observations are immutable.
9. POST /reports/{id}/explanations with revisionNumber, the lockVersion returned by confirmation and language. Poll GET /reports/{id}/explanations/{explanationId}. GET /reports/{id}/explanations/latest?language=en returns only validated content.
10. POST /reports/{id}/exports with revisionNumber and explanationId. Repeat the same request for status. GET /reports/{id}/summary?explanationId=... downloads a UTF-8 text summary after success. POST /reports/{id}/feedback takes category, optional comment and optional explanationId.
11. POST /logout ends the session. Obtain a fresh CSRF token before logging in again.

## Deletion

DELETE /reports/{id} blocks access, cancels jobs and queues removal. Poll GET /deletion-requests/{requestId}. DELETE /me queues local account and report deletion and invalidates the current session. It does not remove a Google account. Do not exercise these actions on data you need. The worker removes private files and database records, retaining audit and deletion metadata. Backup expiry and external identity revocation require a deployment policy.

## Extraction and explanations

The worker polls PostgreSQL when enabled. It uses bounded attempts, a ten-minute lease and a final ownership, revision, consent and lease check. API and worker processes must share the same private storage directory. Files are stored with random names and integrity checks. Local disk encryption and access controls are the operator's responsibility.

A synthetic digital PDF containing one line such as `Hemoglobin 11.5 g/dL 12-16` exercises the parser. Scans and images require Tesseract. The parser accepts only known labels and simple value, unit and interval layouts. A simple printed interval is treated as inclusive. Ambiguous values remain undetermined. OCR is used for blank-text PDF pages. Mixed layouts and omitted rows require further work.

For explanations, map active test_catalog codes (see CbcParser) to reviewed knowledge_passages via passage_tests. Each passage must belong to an APPROVED knowledge_documents version with reuse permission and review metadata in the requested language. No clinical material is seeded. Only generic educational passages suitable for any result of the mapped test should be approved. Keep approved source versions immutable.

The worker calls Ollama at 127.0.0.1:11434. It sends comparison categories and candidate educational passages. The model selects indices. The server checks the selection against approved passages again, renders the exact text and links citations. VALIDATED describes these software checks only. Missing configuration, unavailable models or unsupported rows cannot produce a validated explanation.

## Before real use

Complete individual authentication, HTTPS and secure cookies, identity/session revocation, rate limits, isolated file parsing and malware scanning, encrypted storage, retention and restore tests, worker monitoring, reviewed clinical sources, language review, accessibility testing and end-to-end accuracy evaluation. Native mobile PKCE and production deployment remain separate work.
