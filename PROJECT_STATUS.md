# AccessFlow — Implementation Status

> Last verified: 2026-12-08  
> Repository: `sreelekha-22/accessflow`  
> Default branch: `main`

## Current state

**Phase:** Local JWT authentication implemented and CI-verified; request persistence is next.

The repository contains the documentation scaffold, MVP requirements, Spring Boot application skeleton, local JWT login/token validation, role-bearing principals, and a prepared Microsoft Entra resource-server profile.

## Verified progress

- [x] GitHub repository and write access verified.
- [x] Persistent engineering instructions and resume mechanism added.
- [x] MVP workflow and acceptance criteria documented.
- [x] Java 21 / Spring Boot 4.2.0 / Maven project configured.
- [x] Spring Boot application entry point and health endpoint added.
- [x] Local JWT login endpoint: POST /api/v1/auth/token.
- [x] Stateless Bearer-token validation with Spring Security.
- [x] Local in-memory development roles: REQUESTER, APPROVER, IT_FULFILLER, ADMIN.
- [x] Authenticated identity endpoint: GET /api/v1/auth/me.
- [x] Local passwords and JWT signing secret supplied through environment variables.
- [x] Microsoft Entra issuer/audience resource-server profile prepared.
- [x] JWT integration tests authored and passed in CI.
- [x] GitHub Actions Maven verification passed.
- [ ] Persistence-backed access-request submission and retrieval.
- [ ] Approval, rejection, cancellation, and fulfillment.
- [ ] Endpoint-level role authorization for workflow actions.
- [ ] Transactional audit history.
- [ ] Entra tenant configuration and end-to-end SSO test.

## Authentication design

| Mode | Current status |
|---|---|
| Local JWT | Implemented and CI-verified |
| Local users | In-memory, environment-supplied passwords, BCrypt |
| JWT claims | Subject, issuer, issue/expiry timestamps, roles |
| Token algorithm | HS256 for local-only token issuance |
| Production SSO | Entra resource-server profile prepared; tenant/app registration and role-claim mapping still required |
| Frontend SSO | React/MSAL authorization-code flow with PKCE planned; not implemented |

Local accounts are development-only. Production should use the organization's Entra tenant rather than AccessFlow-managed employee passwords. The API must receive an Entra **access token for the AccessFlow API**, not an ID token.

## Technical decisions

| Area | Current status |
|---|---|
| Java / Spring Boot | Java 21 / Spring Boot 4.2.0 |
| Build | Maven |
| Architecture | Modular monolith |
| Web / security | Spring MVC and Spring Security |
| Persistence | Not yet added; PostgreSQL intended |
| Kafka / Redis / AWS | Deferred until concrete use cases exist |

## CI verification

GitHub Actions run **#31** completed successfully for commit `2931038618c63d1cdeb4d86be550fc86d1d4ee16`.

- Maven `verify`: passed
- Tests: 5 run, 0 failures, 0 errors, 0 skipped
- Test classes: application context, health controller, JWT authentication integration

An earlier run found a Java generic type mismatch in JWT role conversion. It was fixed, and the subsequent run passed. The successful run verifies compilation and tests for that commit.

## Next implementation tasks

1. Add PostgreSQL persistence and local Docker Compose configuration.
2. Implement request submission and retrieval using the authenticated principal as requester identity.
3. Add integration tests for validation, persistence, and retrieval.
4. Implement approval/rejection/cancellation/fulfillment with endpoint-level role authorization.
5. Add transactional audit history.
6. Complete Entra app-role claim mapping when the organization's intended role configuration is available.

## Current resume point

**Resume at Task 1: add PostgreSQL persistence and local development configuration, then implement the request submission/retrieval slice.**

## Milestone history

- 2026-12-07 — Repository documentation scaffold created.
- 2026-12-08 — MVP workflow baseline documented.
- 2026-12-08 — Java 21 / Spring Boot application skeleton and health endpoint added.
- 2026-12-08 — Local JWT login, Bearer-token validation, role-bearing claims, current-user endpoint, tests, and Entra resource-server profile added.
- 2026-12-08 — GitHub Actions run #31 passed: Maven verify, 5 tests, 0 failures.
