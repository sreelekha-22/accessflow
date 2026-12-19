# AccessFlow — Implementation Log

Add new entries at the top. Preserve historical entries.

---

## 2026-12-19 — Responsive browser verification

**Type:** Responsive layout regression testing

### Added

- Added a Playwright browser test for the requester dashboard at 390px phone, 768px tablet, and 1280px desktop widths.
- Verified the primary request-list heading remains visible at every width.
- Verified the document has no page-level horizontal overflow at all three breakpoints.
- Ran the real-browser axe scan after resizing to the desktop viewport.

### Validation

- Browser E2E run #23 passed all 4 Chromium scenarios (0 failures; 9.9 seconds total).
- Workflow: https://github.com/sreelekha-22/accessflow/actions/runs/50491414995
- Verified commit: 0cc919ad163edbeb1d7443c8d2acce6b7e8cbc87.
- Frontend CI run #43 passed all 11 unit/component/accessibility tests, strict TypeScript, and production build.
- Workflow: https://github.com/sreelekha-22/accessflow/actions/runs/50491414999

### Remaining

- Manual screen-reader verification.

### Resume point

Perform a manual screen-reader pass; do not claim full accessibility conformance based on automated checks alone.

---

## 2026-12-19 — Accessibility scans across every role dashboard

**Type:** Full frontend browser accessibility coverage

### Added

- Extended the Chromium/axe-core checks from sign-in and requester dashboard to approver and IT fulfiller dashboards.
- All four screens are scanned with WCAG 2.0 A/AA and WCAG 2.1 AA rules, including the real-browser color-contrast rule.
- Corrected low-contrast request metadata and status badge text discovered on the approver dashboard.
- The same shared styles improve status readability across requester and IT fulfilment views.

### Validation

- Browser E2E run #22 passed all 3 workflow scenarios and all 4 browser axe scans (3 tests, 0 failures; 10.0 seconds total).
- Workflow: https://github.com/sreelekha-22/accessflow/actions/runs/50491043619
- Verified commit: 4c283c820835238c931fe72eecde1ae3bc315b8b.
- Frontend CI run #42 passed all 11 unit/component/accessibility tests, strict TypeScript, and production build.
- Workflow: https://github.com/sreelekha-22/accessflow/actions/runs/50491043654

### Remaining

- Manual screen-reader verification.

### Resume point

Perform a manual screen-reader pass and verify the UI at supported responsive breakpoints.

---

## 2026-12-19 — Real-browser color-contrast verification

**Type:** Browser-rendered accessibility verification

### Added

- Extended Playwright tests to inject axe-core into Chromium and scan the actual rendered sign-in and requester dashboard screens.
- Enabled WCAG 2.0 A/AA and WCAG 2.1 AA checks including the color-contrast rule (unlike jsdom scans, which still omit color contrast).
- Fixed sign-in contrast issues in eyebrow, muted, and footnote text.
- Fixed requester dashboard contrast issues in user metadata, secure indicator, empty-state text, and footer.
- Chose a darker secondary text color and verified the rendered result in a real browser.

### Validation

- Browser E2E run #20 passed all 3 scenarios (0 failures; 10.1 seconds total) and both browser axe scans.
- Workflow: https://github.com/sreelekha-22/accessflow/actions/runs/50490593932
- Frontend CI run #40 passed: 11 unit/component/accessibility tests, strict TypeScript, and production build.
- Workflow: https://github.com/sreelekha-22/accessflow/actions/runs/50490593993
- Maven CI run #229 passed.
- Workflow: https://github.com/sreelekha-22/accessflow/actions/runs/50490593963

### Remaining

- Manually verify screen-reader behavior.
- Extend real-browser axe scans to approver and IT fulfiller dashboards.

### Resume point

Extend browser accessibility checks to every role-specific screen, then perform a manual assistive-technology pass.

---

## 2026-12-19 — Cross-requester ownership isolation

**Type:** Local identity fixture and end-to-end authorization verification

### Added

- Added a second local-only REQUESTER identity, `requester2`, to the in-memory development user configuration.
- Added optional `ACCESSFLOW_REQUESTER2_PASSWORD`; it falls back to the primary local requester password if not supplied.
- Added an authentication integration test verifying requester2 receives the REQUESTER role.
- Added a third Playwright scenario: requester1 creates a request; requester2 cannot see it in their list, retrieve its details, retrieve its audit history, or cancel it; requester1 retains access and can cancel it.
- Owner-scoped detail, audit, and cancel attempts by requester2 all return HTTP 404, avoiding disclosure of another user's record existence.

### Validation

- Maven CI run #221 passed after adding the second local identity and authentication test.
- Browser E2E CI run #17 passed all 3 Chromium scenarios (0 failures; 9.1 seconds total).
- Workflow: https://github.com/sreelekha-22/accessflow/actions/runs/50489949461
- Verified commit: 5e3fb34837d6e33f4f1ff1ef7355e8142a6fb458.
- Frontend CI run #37 passed: 11 tests, strict TypeScript, and production build.
- Workflow: https://github.com/sreelekha-22/accessflow/actions/runs/50489673608

### Security boundary

- The second identity exists only in the `local` profile's in-memory user store for development and testing.
- It does not add a production user store or change the planned Entra ID identity model.

### Remaining

- Manually verify color contrast and screen-reader behavior.

### Resume point

Perform manual accessibility checks and continue production identity planning when the organization's Entra tenant/app-role configuration is available.

---

## 2026-12-19 — Expanded browser coverage for cancellation, rejection, and authorization

**Type:** Real-browser workflow and security verification

### Added

- Added a second Playwright Chromium scenario against the live Spring Boot API and PostgreSQL.
- Verified requester cancellation of a pending request.
- Verified approver rejection with a persisted reason.
- Verified requester views both final statuses and the corresponding CANCELLED/REJECTED audit events.
- Verified a valid REQUESTER JWT receives HTTP 403 when calling the APPROVER-only pending queue endpoint.
- Kept the original full happy-path scenario covering submission, approval, fulfillment, and audit history.

### Validation

- Browser E2E CI run #11 passed: 2 Chromium scenarios, 0 failures; both tests completed in 6.2 seconds total.
- Workflow: https://github.com/sreelekha-22/accessflow/actions/runs/50489400426
- Verified commit: 6d567ddd3c7c95f75835834b9c0bc1de1f038d86.
- Frontend CI run #36 passed: 11 unit/component/accessibility tests, strict TypeScript, and production build.
- Workflow: https://github.com/sreelekha-22/accessflow/actions/runs/50489400416
- Maven CI run #212 passed.
- Workflow: https://github.com/sreelekha-22/accessflow/actions/runs/50489400403

### Remaining

- Add cross-requester ownership-isolation browser coverage; current local in-memory authentication has one REQUESTER account.
- Manually verify color contrast and screen-reader behavior.

### Resume point

Add a second isolated local requester identity for ownership-boundary tests, without weakening production identity design.

---

## 2026-12-19 — PostgreSQL-backed Playwright browser workflow

**Type:** End-to-end integration verification

### Added

- Added Playwright and a dedicated Chromium browser-test configuration.
- Added a real-browser test that signs in as the requester, submits a request, signs in as the approver and approves it, signs in as IT fulfiller and marks it fulfilled, then signs in as requester and verifies the final status and audit events.
- Added a separate GitHub Actions workflow with PostgreSQL 16, Java 21, Node.js 22, an ephemeral JWT signing key, temporary local test accounts, and a live Spring Boot process.
- Added strict TypeScript checking for Playwright configuration and test files.
- Scoped Vitest to `frontend/src` so browser specs are not incorrectly executed in jsdom.
- Pinned the browser E2E runner to Ubuntu 24.04 because the selected Playwright version does not support the newer ubuntu-latest image.
- Corrected Playwright assertions to target the notification banner while the list's accessible loading announcement is also present.

### Validation

- Browser E2E run #9 passed on commit `bd42f3aacc5ec4253bde70973588d8c4a3e91da1`.
- Chromium browser scenario passed: requester submit → approver approve → IT fulfill → requester audit.
- Browser scenario execution: 3.1 seconds; workflow completed successfully.
- Workflow: https://github.com/sreelekha-22/accessflow/actions/runs/50489188639
- Frontend CI run #34 passed: 11 tests, strict TypeScript and production build.
- Workflow: https://github.com/sreelekha-22/accessflow/actions/runs/50489188583

### Remaining

- Add real-browser rejection, cancellation, and role/ownership-denial scenarios.
- Manually verify color contrast and screen-reader behavior.

### Resume point

Expand Playwright coverage for negative and authorization paths without replacing the completed backend lifecycle.

---

## 2026-12-19 — Automated accessibility scans

**Type:** Frontend accessibility verification

### Added

- Added axe-core to the frontend test toolchain.
- Added WCAG 2.0 A/AA and WCAG 2.1 AA automated scans for the sign-in page and requester dashboard.
- Automated scans intentionally exclude color-contrast because browser rendering and actual deployed fonts/colors require manual verification; this is not a claim of full accessibility conformance.

### Validation

- Frontend CI run #25 passed: 2 test files, 11 tests (4 API-client, 5 React component, 2 axe scans).
- Strict TypeScript check passed.
- Vite 7.1.12 production build passed.
- Workflow: https://github.com/sreelekha-22/accessflow/actions/runs/50488583259
- Verified commit: 9604493a90e15a4b97e4b65e42bc8dc9eba5f389.

### Remaining

- Real-browser end-to-end tests against the actual Spring Boot API and PostgreSQL.
- Manual contrast and screen-reader verification.

---

## 2026-12-19 — React component workflows and accessibility baseline

**Type:** Frontend test coverage and accessibility improvements

### Added

- Added React Testing Library, user-event, and jest-dom with automatic cleanup between component tests.
- Added requester component tests for role-aware navigation, own-request loading, and complete request submission.
- Added approver component test for pending queue rendering and mandatory rejection-reason interaction.
- Added IT fulfiller component test for approved queue rendering and fulfillment action.
- Added keyboard-navigation smoke test for primary navigation.
- Added explicit accessible labels to role navigation and marked decorative navigation icons as hidden from assistive technology.
- Added polite live announcements for request and audit loading states.
- Added visible focus styling and reduced-motion preference support.
- Kept server-side Spring Security as the actual authorization boundary.

### Validation

- Frontend CI run #23 passed on commit 20978507bd7f603de75df97549be2f4a47563afd.
- Vitest: 2 test files, 9 tests passed (4 API-client + 5 React component tests).
- Strict TypeScript check passed.
- Vite 7.1.12 production build passed.
- Workflow: https://github.com/sreelekha-22/accessflow/actions/runs/50488402197

### Remaining frontend work

- Add axe-based automated accessibility scanning and manually verify with screen readers.
- Add browser-level end-to-end tests that exercise the frontend against the real API and PostgreSQL.
- Production Entra/MSAL remains dependent on organization tenant and app-role configuration.

### Resume point

Add real-browser end-to-end coverage and automated accessibility scanning; preserve the current local JWT workflow during development.

---

## 2026-12-16 — Initial React frontend and API integration

**Type:** User interface and frontend build pipeline

### Added

- Added a React 19 + TypeScript + Vite application in `frontend/`.
- Added local JWT sign-in against `POST /api/v1/auth/token` and identity/role loading through `GET /api/v1/auth/me`.
- Added role-aware navigation for REQUESTER, APPROVER, and IT_FULFILLER.
- Added requester UI for request submission, own-request list, pending cancellation, and audit history.
- Added approver UI for pending queue, approval, and rejection with a mandatory reason field.
- Added IT fulfiller UI for approved queue and fulfillment action.
- Added Vite development proxy from `/api` to the Spring Boot API on port 8080.
- Added a dedicated GitHub Actions workflow for strict TypeScript checking and Vite production build.
- Fixed type-only imports for verbatim module syntax, Spring ProblemDetail error parsing, failed-login token cleanup, and Vite client type declarations.

### Security boundary

- This UI currently uses the local development JWT flow and browser localStorage. It is not a production authentication/storage recommendation.
- Production Entra/MSAL integration remains pending tenant configuration and a deliberate token-storage/hosting design.
- API authorization remains enforced by Spring Security; hiding navigation is not treated as an authorization boundary.

### Validation

- Frontend CI run #3 passed on commit 85769941d28835dc0b09ed27dd053aee248890b1: Node.js 22 dependency installation, strict TypeScript check (`tsc -b`), and Vite 7.1.12 production build all succeeded.
- Added Vitest + jsdom and four API-client tests: local login request contract, Bearer-token attachment, rejection-reason payload, and HTTP 401 token cleanup/event dispatch.
- Frontend CI run #8 passed: 1 test file, 4 tests passed; strict TypeScript check and Vite production build also passed.
- Workflow: https://github.com/sreelekha-22/accessflow/actions/runs/49846844969.

### Resume point

Add component-level UI tests, keyboard/accessibility coverage, and improve loading/error interaction states.

---

## 2026-12-16 — Versioned database migrations and PostgreSQL verification

**Type:** Database schema lifecycle and deployment readiness

### Added

- Added Flyway V1 to create the core access_requests table and its requester/status queue indexes.
- Added Flyway V2 to add fulfillment metadata, create access_request_audit, and add the audit lookup index.
- Added the Spring Boot 4 spring-boot-starter-flyway and PostgreSQL Flyway database module.
- Replaced Hibernate schema auto-update with ddl-auto=validate.
- Configured baseline-on-migrate at version 1 so an existing pre-Flyway schema can baseline and receive the additive V2 migration. This legacy adoption path still requires a rehearsed backup/restore and schema check before production.
- Added H2 Flyway migration coverage and a PostgreSQL 16.16 CI service.
- Added a conditional PostgreSQL migration integration test; it verifies both expected tables, Flyway version 2, and Hibernate schema validation.

### Validation

- Initial CI attempts exposed missing Spring Boot 4 Flyway auto-configuration (bare flyway-core is insufficient) and then an H2 driver override in the PostgreSQL test profile. Both were corrected.
- GitHub Actions run #123 passed for commit 4450ae2d8f206239d79ecfd44a69b8ce3a996fe9.
- Maven verify: BUILD SUCCESS; 25 tests, 0 failures, 0 errors, 0 skipped.
- H2 migrations passed; PostgreSQL 16.16 applied both migrations successfully and Hibernate schema validation passed.
- Added a second PostgreSQL integration test that creates a pre-Flyway schema, baselines it at version 1, applies V2, and verifies the fulfillment column and audit table.
- GitHub Actions run #132 passed: Maven verify BUILD SUCCESS; 26 tests, 0 failures, 0 errors, 0 skipped.
- Run URL: https://github.com/sreelekha-22/accessflow/actions/runs/49763958087.

### Resume point

Review and rehearse the legacy database baseline/adoption procedure, then decide whether approver assignment/routing is required by the MVP.

---

## 2026-12-16 — Optimistic concurrency integration test

**Type:** Reliability and concurrent state transition verification

- Added a two-thread integration test with two independent database transactions loading the same pending request.
- The transactions race an approval and a rejection after both have read the same entity version.
- Asserted exactly one transaction succeeds and exactly one receives an optimistic-lock conflict; the final persisted state is the successful decision.
- GitHub Actions run #108 passed for commit 786c52f8e0281574e5a81c3f1c05b0e8fdd85812.
- Maven verify: BUILD SUCCESS; 24 tests, 0 failures, 0 errors, 0 skipped.
- AccessRequestIntegrationTest: 19 tests.
- Run URL: https://github.com/sreelekha-22/accessflow/actions/runs/49762468662.

### Resume point

Add production database migrations and schema validation.

---

## 2026-12-16 — Requester cancellation, IT fulfillment, and transactional audit

**Type:** Business workflow, authorization, persistence, and auditability

### Added

- Added CANCELLED and FULFILLED request states.
- Added requester-only cancellation endpoint: POST /api/v1/requests/{id}/cancel.
- Cancellation is restricted to the authenticated owner and PENDING_APPROVAL state. A non-owner receives 404; an invalid state returns 409.
- Added IT fulfiller queue: GET /api/v1/requests/fulfillment.
- Added fulfiller-only endpoint: POST /api/v1/requests/{id}/fulfill.
- Fulfillment is restricted to APPROVED requests and records fulfilledBy/fulfilledAt.
- Added AccessRequestAudit entity, read/save-only repository interface, and response DTO.
- Audit entries record request ID, action, previous/new status, actor identity/role, optional reason, and timestamp.
- Added audit entries for submission, approval, rejection, cancellation, and fulfillment.
- Added requester-owner-only GET /api/v1/requests/{id}/audit.
- Audit insertion and request state changes execute in the same @Transactional service method.
- Added integration tests for cancellation ownership, role checks, transition rules, fulfillment queue, fulfillment metadata, audit events, and audit access control.

### Design decisions and limitations

- Requester cancellation does not accept an actor ID or requester ID from the body; it uses the authenticated principal.
- IT fulfillment does not claim that AccessFlow has actually provisioned target-system permissions. It records the fulfiller's completion of the internal workflow only.
- Audit append-only behavior is enforced through the application repository surface (save/read only) and non-updatable entity columns. This is not tamper-proof against privileged direct database changes.
- Audit history is currently readable by the owning requester only; administrator/auditor access is not yet implemented.
- JPA @Version remains the concurrency guard; a dedicated two-transaction integration test is still pending.

### Validation

- Source and integration tests committed to main.
- GitHub Actions run #101 passed for commit 80c8051b3a83ee10c6570b008d468d20ae7c582c.
- Maven verify: BUILD SUCCESS; 23 tests, 0 failures, 0 errors, 0 skipped.
- AccessRequestIntegrationTest: 18 tests; AuthControllerIntegrationTest: 3 tests; remaining application/health tests included in the total.
- Run URL: https://github.com/sreelekha-22/accessflow/actions/runs/49762087110.

### Resume point

Add a dedicated optimistic-concurrency integration test using two transactions.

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

- First CI attempt failed at compilation because the JWT property placeholder contained an illegal Java escape. Corrected the annotation to use the normal Spring property placeholder.
- GitHub Actions run #81 passed for commit 1f85599de481b31c43c0c249d4add7b3428ce220.
- Maven verify: BUILD SUCCESS; 15 tests, 0 failures, 0 errors, 0 skipped.
- AccessRequestIntegrationTest: 10 tests covering requester and approver workflows.
- Run URL: https://github.com/sreelekha-22/accessflow/actions/runs/49746505326

### Resume point

Implement requester cancellation and IT fulfillment with role checks and state-transition tests.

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

- Added Spring Data JPA and PostgreSQL/H2 persistence.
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

