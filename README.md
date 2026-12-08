# AccessFlow

AccessFlow is an internal IT access-request-management application. Its MVP workflow is documented in docs/requirements/MVP_REQUIREMENTS.md.

## Current implementation

The repository contains:
- Java 21 / Spring Boot 4.2.0 application
- Local JWT login and Bearer-token validation
- Local development roles: REQUESTER, APPROVER, IT_FULFILLER, ADMIN
- PostgreSQL persistence using Spring Data JPA
- Request submission and requester-scoped retrieval
- Requester-role authorization enforced by Spring Security
- Prepared Microsoft Entra ID JWT resource-server profile
- GitHub Actions Maven verification workflow

Approval, rejection, cancellation, fulfillment, and transactional audit history are not implemented yet.

## Technology and architecture

- Java 21, Spring Boot 4.2.0, Maven
- Spring MVC, Spring Security, OAuth2 Resource Server
- Spring Data JPA / Hibernate
- PostgreSQL for local development and intended deployment
- H2 only for automated integration tests

The first implementation is a modular monolith. Kafka, Redis, and AWS integrations will be introduced only when their use cases are implemented and tested.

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

   The database defaults match the included Docker Compose configuration. Override DB_URL, DB_USERNAME, and DB_PASSWORD when needed. Never use these local defaults in a shared or production environment.

3. Start the app:

       mvn spring-boot:run

## Local API walkthrough

Login to obtain a short-lived local JWT:

    POST http://localhost:8080/api/v1/auth/token
    Content-Type: application/json

    {
      "username": "requester",
      "password": "<local-password>"
    }

Submit a request with the returned Bearer token:

    POST http://localhost:8080/api/v1/requests
    Authorization: Bearer <access-token>
    Content-Type: application/json

    {
      "targetResource": "Finance Portal",
      "requestedAccessLevel": "READ_ONLY",
      "businessJustification": "Need to review monthly finance reports."
    }

The API derives requester identity from the authenticated token. The request starts in PENDING_APPROVAL.

- GET /api/v1/requests — list the authenticated requester's requests.
- GET /api/v1/requests/{id} — retrieve one of the authenticated requester's requests.
- GET /api/v1/auth/me — inspect the authenticated identity and roles.
- GET /api/v1/health — public health check.

Only the REQUESTER role can submit or retrieve requests in this initial slice. A request owned by another user is returned as 404 to avoid disclosing its existence.

## Tests

    mvn verify

Automated tests use an isolated in-memory H2 database; they do not require Docker or a running PostgreSQL instance. The local application uses PostgreSQL.

## Database notes

Hibernate schema auto-update is enabled only for the local development profile. A production deployment must use versioned database migrations and schema validation; production migration setup is not yet implemented.

See docs/security/AUTHENTICATION_AND_SSO.md for local JWT and future Microsoft Entra integration. Never commit real secrets.

## Repository workflow

Read AGENTS.md, PROJECT_STATUS.md, and IMPLEMENTATION_LOG.md before continuing implementation. GitHub is the source of truth for code and implementation progress.
