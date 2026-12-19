# AccessFlow

AccessFlow is an internal IT access-request-management application. Its MVP workflow is documented in docs/requirements/MVP_REQUIREMENTS.md.

## Current implementation

- Java 21 / Spring Boot 4.2.0 modular monolith
- Local JWT login and Bearer-token validation
- Local development roles: REQUESTER (two local accounts), APPROVER, IT_FULFILLER, ADMIN
- PostgreSQL persistence using Spring Data JPA
- Request submission and requester-scoped retrieval
- Approver queue, approval, and rejection endpoints
- Requester cancellation of own pending requests
- IT fulfillment queue and approved-request fulfillment
- Transactional audit entries for submission, approval, rejection, cancellation, and fulfillment
- Requester-scoped audit-history retrieval
- Mandatory rejection reason, valid-state transition checks, and optimistic locking
- Prepared Microsoft Entra ID JWT resource-server profile

Requester workflow passed CI in run #58. The approver queue and approval/rejection slice passed CI in run #81. The cancellation, fulfillment, audit, and concurrent-transition implementation passed GitHub Actions run #108: 24 tests, 0 failures, 0 errors, 0 skipped. See [the workflow run](https://github.com/sreelekha-22/accessflow/actions/runs/49762468662).

## Frontend

A React 19 + TypeScript + Vite frontend is available in `frontend/`. It currently supports local JWT sign-in, role-aware navigation, requester submission/tracking/cancellation/audit history, approver decisions, and IT fulfillment.

Run the API and PostgreSQL as described above, then in a second terminal:

    cd frontend
    npm install
    npm run dev

Open http://localhost:5173. The Vite development server proxies `/api` requests to the Spring Boot server at http://localhost:8080. Configure `VITE_API_BASE_URL` only when the API is hosted at a different origin; production hosting must also configure HTTPS, restrictive origins, and appropriate token storage. The current browser token storage is intended for this local development UI, not a production SSO deployment.

Frontend component/API tests and production build:

    cd frontend
    npm test
    npm run build

The frontend suite contains four API-client tests, five React component tests, and two axe-core accessibility scans for sign-in and the requester dashboard (11 tests total). Frontend CI run #33 passed all tests, strict TypeScript checking, and the production build. Automated scans currently exclude color-contrast; manually verify contrast and screen-reader behavior. Three Playwright Chromium scenarios passed against a real Spring Boot API and PostgreSQL: full requester → approver → IT fulfiller → audit workflow; cancellation, rejection, and requester-token HTTP 403 role denial; and cross-requester isolation (no list/detail/audit/cancel access for a second requester). See [Browser E2E run #17](https://github.com/sreelekha-22/accessflow/actions/runs/50489949461). Real-browser axe scans including color contrast now pass on sign-in and all requester, approver, and IT fulfiller dashboards. Responsive browser checks pass at phone (390px), tablet (768px), and desktop (1280px) widths without page-level horizontal overflow. Manual screen-reader verification remains future work.

GitHub Actions runs frontend tests/build checks when frontend files change and runs a PostgreSQL-backed browser E2E workflow when application/frontend files change.

## Technology

- Java 21, Spring Boot 4.2.0, Maven
- Spring MVC, Spring Security, OAuth2 Resource Server
- Spring Data JPA / Hibernate
- PostgreSQL for local development
- H2 for automated integration tests

Kafka, Redis, and AWS integrations remain deferred until their use cases are implemented and tested.

## Run locally

Prerequisites: JDK 21, Maven 3.6.3 or later, and Docker Desktop.

1. Start PostgreSQL:

       docker compose up -d postgres

2. Set local application environment variables in PowerShell:

       $env:ACCESSFLOW_JWT_SECRET = "<base64-encoded-random-secret-at-least-32-bytes>"
       $env:ACCESSFLOW_REQUESTER_PASSWORD = "<local-password>"
       $env:ACCESSFLOW_APPROVER_PASSWORD = "<local-password>"
       $env:ACCESSFLOW_FULFILLER_PASSWORD = "<local-password>"
       $env:ACCESSFLOW_ADMIN_PASSWORD = "<local-password>"
       $env:DB_PASSWORD = "accessflow-local"

   Override DB_URL, DB_USERNAME, and DB_PASSWORD as needed. Never use local defaults in a shared or production environment.

3. Start the application:

       mvn spring-boot:run

## API

Obtain a local JWT:

    POST /api/v1/auth/token
    Content-Type: application/json

    {"username":"requester","password":"<local-password>"}

Submit a request using the returned Bearer token:

    POST /api/v1/requests
    Authorization: Bearer <access-token>
    Content-Type: application/json

    {
      "targetResource": "Finance Portal",
      "requestedAccessLevel": "READ_ONLY",
      "businessJustification": "Need to review monthly finance reports."
    }

The requester identity is derived from the token. New requests start in PENDING_APPROVAL.

| Method | Endpoint | Required role | Purpose |
|---|---|---|---|
| GET | /api/v1/requests | REQUESTER | List own requests |
| GET | /api/v1/requests/{id} | REQUESTER | Retrieve own request |
| GET | /api/v1/requests/pending-approval | APPROVER | List pending requests |
| GET | /api/v1/requests/fulfillment | IT_FULFILLER | List approved requests awaiting fulfillment |
| GET | /api/v1/requests/{id}/audit | REQUESTER (owner) | View own request audit history |
| POST | /api/v1/requests/{id}/approve | APPROVER | Approve a pending request |
| POST | /api/v1/requests/{id}/reject | APPROVER | Reject with a reason |
| POST | /api/v1/requests/{id}/cancel | REQUESTER (owner) | Cancel own pending request |
| POST | /api/v1/requests/{id}/fulfill | IT_FULFILLER | Mark approved request fulfilled |
| GET | /api/v1/auth/me | Any authenticated user | Inspect identity and application roles |
| GET | /api/v1/health | Public | Health check |

Reject example:

    POST /api/v1/requests/{id}/reject
    Authorization: Bearer <approver-access-token>
    Content-Type: application/json

    {"reason":"Business justification does not explain the access need."}

Only pending requests can be approved, rejected, or cancelled; only approved requests can be fulfilled. Invalid/repeated transitions return HTTP 409. Requester identity and fulfiller/reviewer identity are derived from the authenticated principal. Audit history is visible only to the owning requester. Audit records are append-only through the application repository surface; each event is persisted in the same transaction as its state change.

## Tests

Backend tests:

    mvn verify

Frontend unit/component/accessibility tests and production build:

    cd frontend
    npm test
    npm run build

Browser E2E (requires a running local API + PostgreSQL, local role passwords, and Chromium):

    cd frontend
    npx playwright install chromium
    $env:ACCESSFLOW_E2E_REQUESTER_PASSWORD = $env:ACCESSFLOW_REQUESTER_PASSWORD
    $env:ACCESSFLOW_E2E_REQUESTER2_PASSWORD = $env:ACCESSFLOW_REQUESTER2_PASSWORD
    $env:ACCESSFLOW_E2E_APPROVER_PASSWORD = $env:ACCESSFLOW_APPROVER_PASSWORD
    $env:ACCESSFLOW_E2E_FULFILLER_PASSWORD = $env:ACCESSFLOW_FULFILLER_PASSWORD
    npm run typecheck:e2e
    npm run test:e2e

The E2E suite covers request submission/approval/fulfillment/audit, cancellation, rejection with reason, and role-based API denial through a real browser. CI starts an isolated PostgreSQL service and Spring Boot process with temporary credentials. Backend unit/integration tests use H2; the PostgreSQL-backed migration and browser workflows run in CI.

## Database and authentication notes

Flyway V1/V2 migrations create the access-request and audit schema, and Hibernate runs with ddl-auto=validate. CI verifies migrations against H2 and PostgreSQL 16.16, including baselining an existing schema at version 1 and applying additive V2. The latest run passed 26 tests (0 failures). Still rehearse the adoption procedure against a real backup before using it with important data. [Workflow](https://github.com/sreelekha-22/accessflow/actions/runs/49763958087).

Local JWT accounts are development-only. The optional `ACCESSFLOW_REQUESTER2_PASSWORD` configures a second local REQUESTER identity for ownership-isolation testing; if omitted it falls back to `ACCESSFLOW_REQUESTER_PASSWORD`. Production authentication is intended to use Microsoft Entra ID SSO. See docs/security/AUTHENTICATION_AND_SSO.md. Never commit real secrets.

## Repository workflow

Read AGENTS.md, PROJECT_STATUS.md, and IMPLEMENTATION_LOG.md before continuing implementation. GitHub is the source of truth for code and implementation progress.
