# AccessFlow — Implementation Status

> Last verified: 2026-12-08  
> Repository: sreelekha-22/accessflow  
> Default branch: main

## Current state

**Phase:** Local authentication and the first persistence-backed requester workflow are implemented and CI-verified.

The application is a Spring Boot modular monolith with local JWT authentication, PostgreSQL/JPA persistence, Docker-based local database setup, and requester-scoped request submission/retrieval.

## Implemented and verified

- [x] GitHub repository and write access verified.
- [x] Persistent engineering instructions and resume mechanism added.
- [x] MVP workflow and acceptance criteria documented.
- [x] Java 21 / Spring Boot 4.2.0 / Maven project configured.
- [x] Stateless local JWT login and Bearer-token validation.
- [x] Local in-memory development roles: REQUESTER, APPROVER, IT_FULFILLER, ADMIN.
- [x] Authenticated identity endpoint: GET /api/v1/auth/me; only application roles are exposed.
- [x] Local passwords and JWT signing secret supplied through environment variables.
- [x] Microsoft Entra issuer/audience resource-server profile prepared.
- [x] PostgreSQL JDBC driver and Spring Data JPA dependencies added.
- [x] Docker Compose PostgreSQL service added.
- [x] Access request JPA entity, repository, service, and REST controller added.
- [x] Request submission derives requester identity from the authenticated principal.
- [x] Request starts in PENDING_APPROVAL and stores timestamps.
- [x] Request list and detail retrieval are scoped to the authenticated requester.
- [x] Backend restricts request endpoints to the REQUESTER role.
- [x] Integration tests cover submission, persistence/retrieval, validation, ownership isolation, and role authorization.
- [x] GitHub Actions Maven verify passed: run #58, 9 tests, 0 failures, 0 errors, 0 skipped.

## Not yet implemented

- [ ] Approval and rejection with mandatory rejection reason.
- [ ] Requester cancellation of pending requests.
- [ ] IT fulfillment of approved requests.
- [ ] Transactional append-only audit history.
- [ ] Explicit optimistic-concurrency handling for state transitions.
- [ ] Versioned database migrations and production schema validation pipeline.
- [ ] Entra tenant configuration, app-role mapping, and end-to-end SSO test.
- [ ] Frontend React/MSAL integration.

## Authentication design

| Mode | Current status |
|---|---|
| Local JWT | Implemented and CI-verified |
| Local users | In-memory, environment-supplied passwords, BCrypt |
| JWT claims | Subject, issuer, issue/expiry timestamps, roles |
| Token algorithm | HS256 for local-only token issuance |
| Production SSO | Entra resource-server profile prepared; tenant/app registration and role-claim mapping still required |
| Frontend SSO | React/MSAL authorization-code flow with PKCE planned; not implemented |

Local accounts are development-only. Production should use the organization's Entra tenant rather than AccessFlow-managed employee passwords. The API must receive an Entra access token for the AccessFlow API, not an ID token.

## Technical decisions

| Area | Current status |
|---|---|
| Java / Spring Boot | Java 21 / Spring Boot 4.2.0 |
| Build | Maven |
| Architecture | Modular monolith |
| Web / security | Spring MVC and Spring Security |
| Persistence | PostgreSQL with Spring Data JPA |
| Local schema handling | Hibernate update for local development only |
| Test database | H2 in-memory |
| Kafka / Redis / AWS | Deferred until concrete use cases exist |

Production schema migrations are not yet configured. Do not use Hibernate auto-update as a production migration strategy.

## CI verification

GitHub Actions run **#58** passed for commit **ee32353c149a07ee44b9bee0cc16f4fb4d3a0773**.

- Maven verify: **BUILD SUCCESS**
- Tests run: 9
- Failures: 0
- Errors: 0
- Skipped: 0
- Test classes: application context, health controller, access-request integration, JWT authentication integration

The workflow run is available at:
https://github.com/sreelekha-22/accessflow/actions/runs/48052635193

Earlier runs exposed missing JPA dependencies, a test parsing issue, the Spring Security 7 bearer-factor authority appearing in the current-user response, and a test that conflated role denial with request ownership. These were corrected before run #58 passed.

## Next implementation tasks

1. Implement approval and rejection with approver authorization, mandatory rejection reason, and valid-state checks.
2. Add requester cancellation and IT fulfillment with role enforcement.
3. Add transactional audit history and concurrency-safe state transitions.
4. Add versioned database migrations and production schema validation.
5. Complete Entra app-role mapping when the organization's intended role configuration is available.

## Current resume point

**Resume at approval/rejection workflow design and implementation.** Inspect current source and tests before extending the state machine.

## Milestone history

- 2026-12-07 — Repository documentation scaffold created.
- 2026-12-08 — MVP workflow baseline documented.
- 2026-12-08 — Java 21 / Spring Boot application skeleton and health endpoint added.
- 2026-12-08 — Local JWT login, Bearer-token validation, current-user endpoint, tests, and Entra resource-server profile added.
- 2026-12-08 — GitHub Actions run #31 passed for authentication baseline.
- 2026-12-08 — PostgreSQL/JPA persistence, Docker Compose, requester submission/retrieval, role/ownership checks, and integration tests implemented.
- 2026-12-08 — GitHub Actions run #58 passed: Maven verify, 9 tests, 0 failures.
