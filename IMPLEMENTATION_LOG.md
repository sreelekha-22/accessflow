# AccessFlow — Implementation Log

Add new entries at the top. Preserve historical entries.

---

## 2026-12-16 — Approver queue and approve/reject workflow implemented

**Type:** Business workflow, authorization, and state transition

### Added

- Added APPROVED and REJECTED states.
- Added reviewedBy, reviewedAt, and rejectionReason persistence fields to AccessRequest.
- Added domain methods for approve and reject; both enforce PENDING_APPROVAL as the only valid source state.
- Added POST /api/v1/requests/{id}/approve.
- Added POST /api/v1/requests/{id}/reject with a required, non-blank reason (maximum 500 characters).
- Added GET /api/v1/requests/pending-approval for APPROVER users to discover work.
- Restricted decision endpoints and pending queue to the APPROVER role.
- Kept requester list/detail endpoints restricted to REQUESTER.
- Added optimistic-lock conflict handling returning HTTP 409.
- Added integration tests for approval, rejection, rejection reason validation, requester denial, approver queue authorization, and repeated decisions.

### Design decisions

- Approval/rejection are synchronous database state transitions; no message broker is required.
- Reviewer identity is derived from the authenticated principal, never accepted from the request body.
- The current approver queue is shared by all APPROVER-role users. Assignment/routing is not implemented.
- JPA @Version prevents silent last-write-wins updates. Optimistic-lock failure maps to HTTP 409; a dedicated two-transaction concurrency test remains future work.
- Rejection reason is persisted on the request. Append-only audit events remain a separate required milestone.
- Only pending requests can transition to APPROVED or REJECTED; repeated decisions return HTTP 409.

### Validation

- Source code and integration tests committed.
- GitHub Actions run #75 is pending/in progress at the time of this log update.
- Do not describe this milestone as CI-passed until run #75 succeeds.

### Resume point

Verify run #75 and correct any failures. Then implement requester cancellation and IT fulfillment.

---

## 2026-12-08 — Request persistence workflow verified in CI

**Type:** CI validation and integration-test corrections

- Added Spring Data JPA and PostgreSQL/H2 dependencies after the initial workflow exposed missing JPA APIs.
- Replaced brittle JSON regular-expression parsing with a small JSON-field extractor.
- Made request tests deterministic by clearing persisted requests before each test.
- Filtered Spring Security's framework-level bearer authentication factor from the current-user API response.
- Isolated ownership testing from role testing.
- GitHub Actions run #58 passed Maven verify: 9 tests, 0 failures, 0 errors, 0 skipped.
- Run URL: https://github.com/sreelekha-22/accessflow/actions/runs/48052635193

### Resume point

Implement approval and rejection with approver authorization, mandatory rejection reason, and valid-state checks.

---

## 2026-12-08 — PostgreSQL persistence and requester request workflow

**Type:** Persistence and first business workflow implementation

- Added PostgreSQL JDBC and Spring Data JPA.
- Added Docker Compose PostgreSQL service and H2 test database.
- Added AccessRequest entity, repository, service, DTOs, and requester endpoints.
- Requester identity is derived from the authenticated principal.
- Request list/detail retrieval is scoped to the authenticated requester.
- Request starts in PENDING_APPROVAL.
- Hibernate schema update is local-only; production migrations remain pending.

---

## 2026-12-08 — Local JWT authentication and Entra SSO preparation

- Added stateless local JWT login and Bearer-token validation.
- Added in-memory development users with BCrypt passwords supplied by environment variables.
- Added /api/v1/auth/token and /api/v1/auth/me.
- Prepared the Entra resource-server profile; real tenant setup and MSAL integration remain pending.
- GitHub Actions run #31 passed authentication tests: 5 tests, 0 failures.
