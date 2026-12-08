# AccessFlow — Implementation Status

> Last verified: 2026-12-08  
> Repository: `sreelekha-22/accessflow`  
> Default branch: `main`

## Current state

**Phase:** Initial local JWT authentication implemented in source; build verification pending.

The repository contains the documentation scaffold, MVP requirements, Spring Boot application skeleton, local JWT login/token validation, role-bearing principals, and a prepared Microsoft Entra resource-server profile.

The Maven build and tests have not yet been executed successfully in an available environment. Do not report authentication as tested until CI or a local Maven run passes.

## Verified progress

- [x] GitHub repository and write access verified.
- [x] Persistent engineering instructions and resume mechanism added.
- [x] MVP workflow and acceptance criteria documented.
- [x] Java 21 / Spring Boot 4.2.0 / Maven project configured.
- [x] Spring Boot application entry point and health endpoint added.
- [x] Local JWT login endpoint authored: POST /api/v1/auth/token.
- [x] Stateless Bearer-token validation authored with Spring Security.
- [x] Local in-memory development roles authored: REQUESTER, APPROVER, IT_FULFILLER, ADMIN.
- [x] Authenticated identity endpoint authored: GET /api/v1/auth/me.
- [x] Local secrets supplied through environment variables; no real credentials committed.
- [x] Microsoft Entra issuer/audience resource-server profile prepared.
- [x] JWT authentication integration tests authored.
- [x] GitHub Actions Maven verification workflow added.
- [ ] Maven build and tests verified by CI.
- [ ] Persistence-backed access-request submission and retrieval.
- [ ] Approval, rejection, cancellation, and fulfillment.
- [ ] Endpoint-level role authorization for workflow actions.
- [ ] Transactional audit history.
- [ ] Entra tenant configuration and end-to-end SSO test.

## Authentication design

| Mode | Current status |
|---|---|
| Local JWT | Implemented in source; not build/test verified |
| Local users | In-memory, environment-supplied passwords, BCrypt |
| JWT claims | Subject, issuer, issue/expiry timestamps, roles |
| Token algorithm | HS256 for local-only token issuance |
| Production SSO | Microsoft Entra integration prepared at resource-server configuration level; tenant/app registration and role-claim mapping still required |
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

## Validation environment

The available shell has Java 21 but no Maven, and shell network access to GitHub failed. GitHub Actions workflow runs were previously not visible. The new security code and tests are committed but **not verified by compilation or test execution**.

## Next implementation tasks

1. Get Maven CI to run and fix any compilation or test failures.
2. Confirm Entra claim-to-role mapping against a representative token or agreed app-role design.
3. Add PostgreSQL persistence and implement request submission/retrieval.
4. Use the authenticated principal as the requester identity; never accept caller-supplied roles or requester identity.
5. Add workflow action authorization and transactional audit records.

## Current resume point

**Resume by verifying the Spring Security/JWT code in CI. Then implement the persistence-backed request submission/retrieval slice.**

## Milestone history

- 2026-12-07 — Repository documentation scaffold created.
- 2026-12-08 — MVP workflow baseline documented.
- 2026-12-08 — Java 21 / Spring Boot application skeleton and health endpoint added.
- 2026-12-08 — Local JWT login, Bearer-token validation, role-bearing token claims, current-user endpoint, tests, and Entra resource-server profile added. Build not yet verified.
