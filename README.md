# AccessFlow

AccessFlow is an internal IT access-request-management application. Its MVP workflow is documented in [MVP requirements](docs/requirements/MVP_REQUIREMENTS.md).

## Current implementation

The repository contains:
- Java 21 / Spring Boot 4.2.0 application skeleton
- Public health endpoint
- Local JWT login and Bearer-token validation
- Local development roles: REQUESTER, APPROVER, IT_FULFILLER, ADMIN
- Prepared Microsoft Entra ID JWT resource-server profile
- CI coverage for application startup, health endpoint, JWT login, invalid credentials, and protected endpoint behavior

The request-management workflow, persistence, approval, fulfillment, and audit history are not implemented yet.

## Technology

- Java 21
- Spring Boot 4.2.0
- Maven
- Spring MVC, Spring Security, OAuth2 Resource Server
- Bean Validation

The first implementation is a modular monolith. PostgreSQL, Kafka, Redis, and AWS integrations will be introduced only when their use cases are implemented and tested.

## Run locally

Prerequisites: JDK 21 and Maven 3.6.3 or later.

Set local environment variables in PowerShell:

```powershell
$env:ACCESSFLOW_JWT_SECRET = "<base64-encoded-random-secret-at-least-32-bytes>"
$env:ACCESSFLOW_REQUESTER_PASSWORD = "<local-password>"
$env:ACCESSFLOW_APPROVER_PASSWORD = "<local-password>"
$env:ACCESSFLOW_FULFILLER_PASSWORD = "<local-password>"
$env:ACCESSFLOW_ADMIN_PASSWORD = "<local-password>"
```

Start the app:

```bash
mvn spring-boot:run
```

Login:

```http
POST http://localhost:8080/api/v1/auth/token
Content-Type: application/json

{
  "username": "requester",
  "password": "<local-password>"
}
```

Use the returned access token as `Authorization: Bearer <token>` on protected endpoints. `GET /api/v1/auth/me` returns the authenticated user and roles. `GET /api/v1/health` is public.

Run tests:

```bash
mvn verify
```

See [Authentication and SSO design](docs/security/AUTHENTICATION_AND_SSO.md) for the local JWT setup and future Microsoft Entra integration. Never commit real secrets.

## Repository workflow

Read [AGENTS.md](AGENTS.md), [PROJECT_STATUS.md](PROJECT_STATUS.md), and [IMPLEMENTATION_LOG.md](IMPLEMENTATION_LOG.md) before continuing implementation. GitHub is the source of truth for code and implementation progress.
