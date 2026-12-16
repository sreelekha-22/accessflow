# AccessFlow — Implementation Status

> Last verified: 2026-12-16  
> Repository: sreelekha-22/accessflow  
> Default branch: main

## Current state

**Phase:** Requester and approver workflows are implemented and CI-verified.

## Implemented and previously verified

- Java 21 / Spring Boot 4.2.0 / Maven modular monolith.
- Stateless local JWT login and Bearer-token validation.
- Local in-memory development roles: REQUESTER, APPROVER, IT_FULFILLER, ADMIN.
- PostgreSQL/JPA persistence configuration and Docker Compose database.
- H2-based integration-test database.
- Request submission with requester identity derived from authenticated principal.
- Requester-scoped request list and detail retrieval.
- Request validation and role/ownership checks.
- GitHub Actions run #58 passed the requester workflow: 9 tests, 0 failures, 0 errors, 0 skipped.

## Approver workflow implemented; CI pending

- [x] Added APPROVED and REJECTED request states.
- [x] Added reviewer identity and decision timestamp fields.
- [x] Added rejection reason field.
- [x] Added approver-only pending request queue.
- [x] Added approver-only POST /api/v1/requests/{id}/approve.
- [x] Added approver-only POST /api/v1/requests/{id}/reject.
- [x] Rejection reason is mandatory, non-blank, and limited to 500 characters.
- [x] Only PENDING_APPROVAL requests can be decided.
- [x] Repeated/invalid decisions return HTTP 409.
- [x] Added JPA optimistic version field (already present) and API handling for optimistic-lock conflicts.
- [x] Added integration tests for approval, rejection, invalid reason, role restrictions, queue access, and repeated decisions.
- [x] GitHub Actions run #81 passed: 15 tests, 0 failures, 0 errors, 0 skipped.

## Not yet implemented

- [ ] Requester cancellation of pending requests.
- [ ] IT fulfillment of approved requests.
- [ ] Transactional append-only audit history.
- [ ] Explicit concurrency integration test using two simultaneous transactions.
- [ ] Versioned database migrations and production schema validation pipeline.
- [ ] Entra tenant configuration, app-role mapping, and end-to-end SSO test.
- [ ] Frontend React/MSAL integration.
- [ ] Approver assignment/routing (the current queue is shared by all APPROVER users).

## State machine

| Current state | Action | Next state | Role |
|---|---|---|---|
| — | Submit | PENDING_APPROVAL | REQUESTER |
| PENDING_APPROVAL | Approve | APPROVED | APPROVER |
| PENDING_APPROVAL | Reject | REJECTED | APPROVER |

No other transitions are currently implemented.

## API surface

| Method | Endpoint | Role |
|---|---|---|
| POST | /api/v1/requests | REQUESTER |
| GET | /api/v1/requests | REQUESTER |
| GET | /api/v1/requests/{id} | REQUESTER |
| GET | /api/v1/requests/pending-approval | APPROVER |
| POST | /api/v1/requests/{id}/approve | APPROVER |
| POST | /api/v1/requests/{id}/reject | APPROVER |

## Technical decisions and limitations

- Java 21 / Spring Boot 4.2.0 / Maven.
- Spring MVC, Spring Security, OAuth2 Resource Server.
- Modular monolith; no premature microservices.
- PostgreSQL with Spring Data JPA for local development; H2 for automated tests.
- JPA @Version protects state updates from lost-update races. Optimistic-lock exceptions are translated to HTTP 409. A dedicated concurrent-transaction test is still pending.
- Rejection reason is stored on the request; append-only audit history is a separate unimplemented milestone.
- Hibernate schema update is local-only. Production migrations are not configured.
- Kafka, Redis, AWS, and separate deployable services remain deferred.

## Authentication

Local JWT is implemented and CI-verified. It uses in-memory local users, BCrypt passwords supplied through environment variables, and HS256 with an environment-supplied secret.

Production SSO is intended to use Microsoft Entra ID. The API resource-server profile is prepared, but tenant registration, app-role mapping, frontend MSAL integration, and real-token testing remain pending. The API must validate an Entra access token for this API, not an ID token.

## CI verification

The requester workflow passed GitHub Actions run #58: Maven verify, 9 tests, 0 failures, 0 errors, 0 skipped.

The approval/rejection implementation passed GitHub Actions run #81 for commit 1f85599de481b31c43c0c249d4add7b3428ce220.

- Maven verify: BUILD SUCCESS
- Tests run: 15
- Failures: 0
- Errors: 0
- Skipped: 0
- AccessRequestIntegrationTest: 10 tests

Workflow: https://github.com/sreelekha-22/accessflow/actions/runs/49746505326

The first approval workflow run exposed an illegal escape in the JWT property placeholder; this was corrected before run #81 passed.

## Next tasks

1. Implement requester cancellation and IT fulfillment.
2. Add transactional append-only audit history for every successful transition.
3. Add a dedicated optimistic-concurrency integration test.
4. Add production database migrations and schema validation.
5. Implement approver assignment/routing if required by the agreed MVP.
6. Implement approver assignment/routing if required by the agreed MVP.
7. Complete Entra configuration when tenant/app-registration details are available.

## Resume point

**Implement requester cancellation and IT fulfillment with role checks, state-transition tests, and transactional audit coverage.**

## Milestone history

- 2026-12-07 — Repository documentation scaffold created.
- 2026-12-08 — Java 21 / Spring Boot app, local JWT, PostgreSQL/JPA and requester workflow added.
- 2026-12-08 — GitHub Actions run #58 passed: requester workflow, 9 tests.
- 2026-12-16 — Approver queue, approval/rejection, reviewer metadata, rejection reason validation, and transition checks implemented.
- 2026-12-16 — GitHub Actions run #81 passed: Maven verify, 15 tests, 0 failures.
