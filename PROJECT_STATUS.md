# AccessFlow — Implementation Status

> Last inspected: 2026-12-19  
> Repository: sreelekha-22/accessflow  
> Default branch: main

## Current state

**Phase:** Backend lifecycle, audit, concurrency protection, and migrations are CI-verified. The React frontend workflows, component tests, accessibility basics, and production build are also CI-verified.

## Frontend — implemented and CI-verified

- [x] Added React 19, TypeScript, and Vite application under `frontend/`.
- [x] Added local JWT sign-in using the existing `POST /api/v1/auth/token` contract and session identity from `GET /api/v1/auth/me`.
- [x] Added role-aware requester, approver, and IT fulfiller navigation.
- [x] Added requester request submission, list, cancellation, and audit-history views.
- [x] Added approver pending queue with approve/reject and required rejection reason.
- [x] Added IT fulfillment queue and mark-fulfilled action.
- [x] Added Vite development proxy to the Spring Boot API.
- [x] Added a dedicated GitHub Actions frontend build workflow.
- [x] Strict TypeScript and Vite production build passed Frontend CI run #3 (Node.js 22; 68 packages installed; build completed successfully).
- [x] Added four frontend API-client tests covering JWT login contract, Bearer-token attachment, rejection payload, and HTTP 401 token cleanup.
- [x] Added five React component tests covering requester navigation/submission, approver rejection, IT fulfillment, and keyboard navigation.
- [x] Added explicit accessible names for navigation, live announcements for loading states, visible keyboard focus, and reduced-motion support.
- [x] Added axe-core WCAG 2.0 A/AA and WCAG 2.1 AA scans for sign-in and all three role dashboards; real-browser scans include color-contrast.
- [x] Frontend CI run #25 passed: 2 test files, 11 tests, strict TypeScript check, Vite production build, and both axe scans.
- [x] Added Playwright Chromium end-to-end tests against a real Spring Boot API and PostgreSQL.
- [x] Happy path: requester submission → approver approval → IT fulfillment → requester audit verification.
- [x] Negative/workflow path: requester cancellation, approver rejection with reason, audit verification, and requester-token denial (HTTP 403) for the approver-only queue.
- [x] Browser E2E CI run #11 passed both scenarios (2 tests, 0 failures); the two browser scenarios completed in 6.2 seconds total.
- [x] Added a second local-only REQUESTER identity (`requester2`) with an optional `ACCESSFLOW_REQUESTER2_PASSWORD` (falls back to the primary requester password for local convenience).
- [x] Added browser coverage proving requester2 cannot see the first request in their list, read its details, retrieve its audit history, or cancel it; all direct owner-scoped API attempts return HTTP 404.
- [x] Browser E2E CI run #23 passed four Chromium scenarios (4 tests, 0 failures; 9.9 seconds total), including responsive viewport checks.
- [x] Added real-browser axe WCAG 2.0 A/AA and WCAG 2.1 AA scans including color-contrast for sign-in, requester, approver, and IT fulfiller screens; all four scans passed.
- [x] Corrected low-contrast sign-in text, dashboard metadata, request details, and status badge colors based on actual browser scan results.
- [x] Added responsive browser checks at 390px (phone), 768px (tablet), and 1280px (desktop); no page-level horizontal overflow.
- [ ] Manually verify screen-reader behavior.
- [ ] Implement production Entra/MSAL authentication only after tenant/app-role configuration is available.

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
- [x] GitHub Actions run #101 passed: 23 tests, 0 failures, 0 errors, 0 skipped.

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
- A dedicated two-transaction approval-versus-rejection integration test passed CI: exactly one decision commits and the competing transaction receives an optimistic-lock conflict.
- Flyway V1/V2 migrations create the request and audit schema; Hibernate uses ddl-auto=validate. H2 and PostgreSQL 16.16 fresh-database migration paths are CI-verified. Legacy-schema baseline adoption is configured at version 1 but still requires a rehearsed backup/restore and migration check before production use.
- Kafka, Redis, AWS, and separate deployable services remain deferred.
- Approver queue is shared by all APPROVER users; assignment/routing is not implemented.
- Production Entra tenant configuration, app-role mapping, frontend MSAL integration, and real-token test remain pending.

## Browser end-to-end verification

- Latest Browser E2E run #23 passed on commit `0cc919ad163edbeb1d7443c8d2acce6b7e8cbc87`.
- Scenario 1: requester submits → approver approves → IT fulfiller marks fulfilled → requester verifies SUBMITTED/APPROVED/FULFILLED audit events.
- Scenario 2: requester cancels a pending request, submits another, receives HTTP 403 for the approver-only queue, approver rejects with a reason, requester verifies final states and audit events.
- Scenario 3: second local requester cannot list, read, audit, or cancel another user's request; owner-scoped API attempts return HTTP 404 and the original owner can still cancel.
- All four Chromium scenarios passed (4 tests, 0 failures; 9.9 seconds total) against a real Spring Boot process and PostgreSQL 16 service using ephemeral CI credentials.
- Real-browser axe scans including color-contrast passed on sign-in, requester, approver, and IT fulfiller dashboards.
- Responsive checks passed at 390px, 768px, and 1280px with no page-level horizontal overflow.
- Workflow: https://github.com/sreelekha-22/accessflow/actions/runs/50491414995
- Previous requester-dashboard contrast verification: https://github.com/sreelekha-22/accessflow/actions/runs/50490593932
- Earlier two-scenario run: https://github.com/sreelekha-22/accessflow/actions/runs/50489400426

## Frontend CI verification

- Frontend CI run #43 passed: 2 test files, 11 tests passed (4 API-client + 5 component + 2 axe accessibility scans); strict TypeScript check and Vite 7.1.12 production build also passed.
- Verified commit: 0cc919ad163edbeb1d7443c8d2acce6b7e8cbc87.
- Workflow: https://github.com/sreelekha-22/accessflow/actions/runs/50491414999
- Previous build and component-test runs remain available in GitHub Actions history.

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

The cancellation/fulfillment/audit implementation passed GitHub Actions run #101 (23 tests, 0 failures).

The dedicated concurrency test also passed GitHub Actions run #108 for commit 786c52f8e0281574e5a81c3f1c05b0e8fdd85812:

- Maven verify: BUILD SUCCESS
- Tests run: 24
- Failures: 0
- Errors: 0
- Skipped: 0
- AccessRequestIntegrationTest: 19 tests

Workflow: https://github.com/sreelekha-22/accessflow/actions/runs/49762468662

Flyway/PostgreSQL verification — run #123:
- Maven verify: BUILD SUCCESS
- Tests run: 25; failures: 0; errors: 0; skipped: 0
- H2 integration tests and fresh PostgreSQL 16.16 migrations passed.
- Both migrations applied; Hibernate schema validation passed.
- A separate legacy-schema test baselined an existing PostgreSQL schema at version 1 and successfully applied V2.
- Latest run #132: Maven verify BUILD SUCCESS; 26 tests, 0 failures, 0 errors, 0 skipped.
- Commit: 7d6cc23c9fe41c1be182720ab109d1e77e9d244f
- Workflow: https://github.com/sreelekha-22/accessflow/actions/runs/49763958087

## Next tasks

1. Manually verify screen-reader behavior; then continue production Entra/MSAL planning when tenant/app-role configuration is available.
2. Decide whether approver assignment/routing is needed by the MVP.
3. Complete Entra/MSAL configuration when tenant/app-registration details are available.
4. Rehearse the legacy database baseline/adoption procedure against a real backup; strengthen audit database permissions and retention before production.

## Resume point

The backend request lifecycle is complete for the current MVP. The React frontend role-specific workflows, eleven unit/component/accessibility tests, and four real-browser scenarios are committed. Frontend CI run #43 passed all eleven tests, strict TypeScript checking, and the Vite production build. Browser E2E run #23 passed lifecycle, cancellation/rejection/role-denial, cross-requester ownership-isolation, and responsive viewport checks against Spring Boot and PostgreSQL. Real-browser axe scans including color contrast passed on sign-in and all three role dashboards. Next manually verify screen-reader behavior. Do not reimplement completed backend workflows.

## Milestone history

- 2026-12-07 — Repository documentation scaffold created.
- 2026-12-08 — Java 21 / Spring Boot app, local JWT, PostgreSQL/JPA and requester workflow added.
- 2026-12-08 — GitHub Actions run #58 passed: requester workflow, 9 tests.
- 2026-12-16 — Approver queue, approval/rejection, reviewer metadata, rejection reason validation, and transition checks implemented; run #81 passed (15 tests).
- 2026-12-16 — Requester cancellation, IT fulfillment, and transactional application-level audit history implemented; run #101 passed (23 tests, 0 failures).
- 2026-12-16 — Two-transaction optimistic concurrency test passed run #108 (24 tests, 0 failures).
- 2026-12-16 — Flyway migrations and PostgreSQL 16.16 migration smoke test passed run #123 (25 tests, 0 failures).
