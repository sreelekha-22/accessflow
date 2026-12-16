# AccessFlow — Implementation Status

> Last inspected: 2026-12-16  
> Repository: sreelekha-22/accessflow  
> Default branch: main

## Current state

**Phase:** Core requester, approver, cancellation, fulfillment, and audit workflows are implemented in source. The latest cancellation/fulfillment/audit commit is awaiting GitHub Actions verification; do not mark it CI-verified until the run completes successfully.

## Implemented and previously CI-verified

- Java 21 / Spring Boot 4.2.0 / Maven modular monolith.
- Stateless local JWT login and Bearer-token validation.
- Local in-memory development roles: REQUESTER, APPROVER, IT_FULFILLER, ADMIN.
- PostgreSQL/JPA persistence configuration and Docker Compose database; H2 integration-test database.
- Request submission and requester-scoped list/detail retrieval.
- Approver pending queue and approve/reject endpoints.
- Mandatory rejection reason (non-blank, max 500 characters).
- JPA optimistic version field and HTTP 409 mapping for optimistic-lock conflicts.
- GitHub Actions run #58 passed requester workflow: 9 tests, 0 failures, 0 errors, 0 skipped.
- GitHub Actions run #81 passed approver workflow: 15 tests, 0 failures, 0 errors, 0 skipped.

## Newly implemented in source — awaiting CI

- [x] Added CANCELLED and FULFILLED request states.
- [x] Requesters can cancel only their own PENDING_APPROVAL request.
- [x] Added IT fulfiller queue: GET /api/v1/requests/fulfillment.
- [x] IT_FULFILLER can fulfill only APPROVED requests.
- [x] Persisted fulfilledBy and fulfilledAt.
- [x] Added append-only-by-application audit entity and repository with no update/delete operations exposed.
- [x] Audits SUBMITTED, APPROVED, REJECTED, CANCELLED, and FULFILLED transitions.
- [x] Writes each audit record in the same @Transactional service operation as its state change.
- [x] Added owner-scoped GET /api/v1/requests/{id}/audit.
- [x] Added integration tests for role restrictions, ownership, valid/invalid transitions, fulfillment metadata, and audit ordering/actor details.
- [ ] GitHub Actions verification of this implementation.

## State machine

| Current state | Action | Next state | Role |
|---|---|---|---|
| — | Submit | PENDING_APPROVAL | REQUESTER |
| PENDING_APPROVAL | Approve | APPROVED | APPROVER |
| PENDING_APPROVAL | Reject with reason | REJECTED | APPROVER |
| PENDING_APPROVAL | Cancel own request | CANCELLED | REQUESTER owner |
| APPROVED | Mark fulfilled | FULFILLED | IT_FULFILLER |

No other transitions are allowed by the current domain methods.

## API surface

| Method | Endpoint | Role |
|---|---|---|
| POST | /api/v1/requests | REQUESTER |
| GET | /api/v1/requests | REQUESTER |
| GET | /api/v1/requests/{id} | REQUESTER (owner) |
| GET | /api/v1/requests/{id}/audit | REQUESTER (owner) |
| GET | /api/v1/requests/pending-approval | APPROVER |
| POST | /api/v1/requests/{id}/approve | APPROVER |
| POST | /api/v1/requests/{id}/reject | APPROVER |
| POST | /api/v1/requests/{id}/cancel | REQUESTER (owner) |
| GET | /api/v1/requests/fulfillment | IT_FULFILLER |
| POST | /api/v1/requests/{id}/fulfill | IT_FULFILLER |

## Audit design

Audit entries contain request ID, action, previous/new status, actor ID, actor role, optional reason, and occurrence timestamp. The repository exposes save and ordered read only; audit columns are marked non-updatable. State mutation and audit insertion run in one Spring transaction, so a failed commit rolls both back.

This is application-level append-only protection, not a tamper-proof security ledger. A database owner or privileged SQL user could still alter rows. Stronger database permissions/trigger enforcement and retention controls are future hardening.

Audit history is currently exposed to the owning requester. No separate administrator/auditor API is implemented.

## Technical decisions and limitations

- Modular monolith; no premature microservices.
- PostgreSQL with Spring Data JPA for local development; H2 for automated tests.
- JPA @Version protects state updates from lost-update races. Optimistic-lock exceptions map to HTTP 409.
- Dedicated two-transaction concurrency integration test remains pending.
- Hibernate schema update is local-only. Production migrations and schema validation are not configured.
- Kafka, Redis, AWS, and separate deployable services remain deferred.
- Approver queue is shared by all APPROVER users; assignment/routing is not implemented.
- Production Entra tenant configuration, app-role mapping, frontend MSAL integration, and real-token test remain pending.

## CI verification history

Requester workflow — run #58:
- Maven verify: passed.
- Tests: 9; failures: 0; errors: 0; skipped: 0.
- https://github.com/sreelekha-22/accessflow/actions/runs/48052635193

Approver workflow — run #81:
- Maven verify: BUILD SUCCESS.
- Tests: 15; failures: 0; errors: 0; skipped: 0.
- Commit: 1f85599de481b31c43c0c249d4add7b3428ce220.
- https://github.com/sreelekha-22/accessflow/actions/runs/49746505326

The cancellation/fulfillment/audit implementation is committed in source but has not yet been verified by CI.

## Next tasks

1. Confirm CI for cancellation, fulfillment, and audit; fix any failures.
2. Add a dedicated optimistic-concurrency integration test using two transactions.
3. Add production database migrations and schema validation.
4. Implement approver assignment/routing only if the MVP requires it.
5. Complete Entra configuration when tenant/app-registration details are available.
6. Consider database-level audit immutability, auditor access, and retention policy before production.

## Resume point

Verify the current cancellation/fulfillment/audit implementation in GitHub Actions. If green, continue with a dedicated optimistic-concurrency integration test; do not reimplement completed workflows.

## Milestone history

- 2026-12-07 — Repository documentation scaffold created.
- 2026-12-08 — Java 21 / Spring Boot app, local JWT, PostgreSQL/JPA and requester workflow added.
- 2026-12-08 — GitHub Actions run #58 passed: requester workflow, 9 tests.
- 2026-12-16 — Approver queue, approval/rejection, reviewer metadata, rejection reason validation, and transition checks implemented; run #81 passed (15 tests).
- 2026-12-16 — Requester cancellation, IT fulfillment, and transactional application-level audit history implemented in source; CI pending.
