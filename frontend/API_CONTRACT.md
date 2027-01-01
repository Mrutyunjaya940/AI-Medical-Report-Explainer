# Spring Boot integration

The Vite proxy forwards /api/v1 to http://localhost:8080. VITE_API_BASE_URL, VITE_BACKEND_ORIGIN, VITE_AUTH_URL, VITE_TIMEOUT (milliseconds), VITE_MAX_MB and VITE_NOTICE_VERSION are public configuration. Default mock mode uses no medical API. Google sign-in navigates to Spring. Use real mode for authentication.

## Routes relative to /api/v1

| Area | Requests |
|---|---|
| Session | GET /oauth2/authorization/google, GET /me, GET /csrf, POST /logout |
| Preferences | PATCH /me/preferences |
| Consent | POST /consents |
| Reports | POST /reports (multipart field file), GET /reports?page=0&size=100, GET /reports/{id}, GET /reports/{id}/document |
| Review | GET and PATCH /reports/{id}/observations, POST /reports/{id}/confirm |
| Explanation | POST /reports/{id}/explanations, GET /reports/{id}/explanations/latest?language=en |
| Export | POST /reports/{id}/exports, GET /reports/{id}/summary?explanationId=… |
| Feedback | POST /reports/{id}/feedback |
| Deletion | DELETE /reports/{id}, DELETE /me, GET /deletion-requests/{id} |

## Assumptions to verify in integration

- The Java configuration currently redirects OAuth success to /app. The SPA also accepts /auth/callback. The server owns /login/oauth2/code/google. Axios sends cookies and reads the CSRF token before mutations. The client generates request IDs on same-origin requests and idempotency keys on mutations. Only the upload controller explicitly consumes the idempotency header.
- Consent uses REPORT_PROCESSING and v1 from the Java service. There is no current-notice endpoint. Add GET /consents/current for dynamic notice text, version and prior grant. Until then consent is requested in each new app session.
- History reads every zero-based page, checks totals and unique IDs, then filters and paginates locally. Add GET /reports/statistics and server-side filter parameters before scaling to large histories.
- The 28 interfaces use the adjacent Java records. UUID, Instant and LocalDate are strings. Language uses en, hi and or. Exact values remain strings. Java reference nullability is inferred for optional observations, timestamps, errors and explanation content. Assumptions include one-based page numbers and top-left source boxes in page dimensions. PATCH sends changed observations with revisionNumber and lockVersion. The backend caps corrections at 100 per request.
- Only matching VALIDATED explanations for READY reports appear. The client does not compute laboratory comparisons. Latest explanation polling uses language and checks revision and report ID. A missing translation requires a user-triggered generation request. Feedback uses category OTHER.
- The Java export service deduplicates requests by report, revision and explanation. The adapter repeats that POST for status up to ten attempts and retrieves summary.txt after SUCCEEDED. Prefer a dedicated GET /exports/{jobId} if available.
- Account deletion invalidates the session immediately. The UI returns to login with pending status. Report deletion polls until completion or failure. Account progress after logout needs a separate authorized status mechanism.
- Validate the session lifecycle, consent rules, error field mapping, PDF coordinates, upload limits, generation and export jobs against a running backend before production. No live backend test is included.
