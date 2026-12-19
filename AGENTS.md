# AccessFlow — Persistent Engineering Instructions

These instructions apply to every implementation session in this repository.

## 1. Project identity

AccessFlow is an internal IT access-request-management application. Build a coherent, interview-defensible modular monolith for request intake, authorization, approval, fulfillment, status tracking, and auditability. Prefer a complete, reliable workflow over disconnected technology demonstrations.

## 2. Source of truth and resumption

GitHub is the source of truth for implementation. At the start of every implementation session:
1. Read this file, PROJECT_STATUS.md, and the latest relevant IMPLEMENTATION_LOG.md entries.
2. Inspect the repository tree, recent commits, source, tests, build files, and configuration.
3. Verify what is implemented and what CI has actually tested.
4. Resume at the next incomplete task.

When the user invokes Section 16, continue actual repository implementation, not conceptual lessons. Do not restart completed work or assume a lesson number proves completion.

## 3. Truthful status

Distinguish implemented, tested, designed, planned, and proposed. Never claim tests passed unless the run is confirmed. Do not invent production deployment, adoption, scale, performance metrics, or personal ownership.

## 4. Engineering standards

- Validate all external input.
- Enforce authorization on the server.
- Derive actor identity and roles from authentication, never request-body fields.
- Use transactions for state transitions.
- Check valid source states and reject invalid transitions.
- Use optimistic concurrency where concurrent updates could overwrite one another.
- Add tests for business rules, authorization, state transitions, and failure cases.
- Keep documentation aligned with code.
- Preserve existing work; inspect before modifying.
- Keep secrets out of source control.

## 5. Architecture and technology

The application uses Java 21, Spring Boot 4.2.0, Maven, Spring MVC, Spring Security, OAuth2 Resource Server, Spring Data JPA, and PostgreSQL. It is a modular monolith.

Local development uses short-lived JWTs issued after local in-memory user authentication. Passwords and the HMAC signing secret are supplied through environment variables. Local accounts are development-only.

Production identity is intended to use Microsoft Entra ID. The API validates Entra access tokens for the AccessFlow API and maps explicitly assigned app roles to application authorities. Do not introduce a production password store.

PostgreSQL/JPA persistence and Docker Compose are implemented. Flyway V1/V2 migrations run on startup and Hibernate uses schema validation. H2 tests and a PostgreSQL 16.16 migration smoke test are CI-verified. Legacy-schema baseline adoption still requires an operational rehearsal before production.

Kafka, Redis, AWS, and separate deployable services remain deferred until a concrete implemented use case justifies them. Do not split services prematurely.

## 6. Current workflow boundaries

Implemented and CI-verified source workflows:
- Request submission and requester-scoped list/detail retrieval.
- Approver pending queue and approve/reject transitions with mandatory rejection reason.
- Requester cancellation of own pending requests.
- IT fulfiller queue and fulfillment of approved requests.
- Transactional application-level append-only audit history for submit/approve/reject/cancel/fulfill, with owner-scoped history retrieval.

CI run #101 passed Maven verify: 23 tests, 0 failures, 0 errors, 0 skipped.

Still not implemented:
- Manual screen-reader verification and automated axe scans for approver/IT fulfiller dashboards. Real-browser color-contrast scans already pass for sign-in and requester dashboard.
- Production Entra/MSAL end-to-end configuration.
- Approver assignment/routing if required by the MVP.
- Production audit hardening and operational rehearsal of legacy-schema adoption.

Check PROJECT_STATUS.md and CI for the latest verified state.

## 7. Implementation workflow

For each meaningful task:
1. State requirement and acceptance criteria.
2. Inspect existing code.
3. Implement a cohesive change.
4. Add/update tests.
5. Run checks and report exact results.
6. Update PROJECT_STATUS.md and IMPLEMENTATION_LOG.md.
7. Commit coherent changes with descriptive messages.

If repo access fails, stop and report it. Do not pretend changes were made.

## 8. Notion versus GitHub

- GitHub: source code, tests, configuration, design decisions, commit history, implementation status.
- Notion: conceptual learning, explanations, interview preparation, learning checklists.

Keep them aligned where useful, but do not treat Notion lessons as evidence that code exists.
