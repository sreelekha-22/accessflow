# AccessFlow

AccessFlow is an internal IT access-request-management application. Its MVP workflow is documented in docs/requirements/MVP_REQUIREMENTS.md.

## Current implementation

- Java 21 / Spring Boot 4.2.0 modular monolith
- Local JWT login and Bearer-token validation
- Local development roles: REQUESTER, APPROVER, IT_FULFILLER, ADMIN
- PostgreSQL persistence using Spring Data JPA
- Request submission and requester-scoped retrieval
- Approver queue, approval, and rejection endpoints
- Mandatory rejection reason and pending-state transition checks
- Optimistic locking on access requests
- Prepared Microsoft Entra ID JWT resource-server profile

Requester workflow and PostgreSQL/JPA test configuration passed CI in run #58. The approval/rejection slice is implemented; its latest CI run is still being verified. Cancellation, IT fulfillment, and audit history are not implemented yet.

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
| POST | /api/v1/requests/{id}/approve | APPROVER | Approve a pending request |
| POST | /api/v1/requests/{id}/reject | APPROVER | Reject with a reason |
| GET | /api/v1/auth/me | Any authenticated user | Inspect identity and application roles |
| GET | /api/v1/health | Public | Health check |

Reject example:

    POST /api/v1/requests/{id}/reject
    Authorization: Bearer <approver-access-token>
    Content-Type: application/json

    {"reason":"Business justification does not explain the access need."}

Only pending requests can be decided. A repeated decision returns HTTP 409. A requester cannot decide requests, and approvers cannot use requester-only list/detail endpoints. The approver queue is the supported review listing in this slice.

## Tests

    mvn verify

Automated tests use H2 and do not require Docker or a running PostgreSQL instance. Local application runs use PostgreSQL.

## Database and authentication notes

Hibernate schema auto-update is enabled only for local development. Production must use versioned database migrations and schema validation; that setup is not implemented yet.

Local JWT accounts are development-only. Production authentication is intended to use Microsoft Entra ID SSO. See docs/security/AUTHENTICATION_AND_SSO.md. Never commit real secrets.

## Repository workflow

Read AGENTS.md, PROJECT_STATUS.md, and IMPLEMENTATION_LOG.md before continuing implementation. GitHub is the source of truth for code and implementation progress.
