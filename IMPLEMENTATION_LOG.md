# AccessFlow — Implementation Log

Add new entries at the top. Preserve historical entries.

---

## 2026-12-08 — Request persistence workflow verified in CI

**Type:** CI validation and integration-test corrections

### Corrections made during verification

- Added the Spring Data JPA starter and PostgreSQL/H2 dependencies after the first workflow attempt showed the JPA APIs were not on the compile classpath.
- Replaced brittle JSON regular-expression parsing in the request integration tests with a small JSON-field extractor.
- Made request test data deterministic by clearing persisted requests before each test.
- Filtered Spring Security's framework-level bearer authentication factor from the current-user API response so that the response contains application roles only.
- Changed the ownership-isolation test to use a different request owner while keeping the caller in the REQUESTER role. This verifies the 404 ownership rule independently of endpoint role authorization.

### Verified result

GitHub Actions run #58 for commit ee32353c149a07ee44b9bee0cc16f4fb4d3a0773 passed.

- Maven verify: **BUILD SUCCESS**
- Tests run: 9
- Failures: 0
- Errors: 0
- Skipped: 0
- Test classes: application context (1), health controller (1), access-request integration (4), JWT authentication integration (3)

Run URL: https://github.com/sreelekha-22/accessflow/actions/runs/48052635193

### Resume point

Implement approval and rejection with approver authorization, mandatory rejection reason, and valid-state checks.

---

## 2026-12-08 — PostgreSQL persistence and requester request workflow

**Type:** Persistence and first business workflow implementation

### Added

- Added Spring Data JPA and PostgreSQL JDBC dependencies.
- Added a local Docker Compose PostgreSQL service.
- Configured local application datasource properties using environment-variable overrides.
- Added H2 as a test-only database and test configuration so automated tests do not require Docker.
- Added the AccessRequest entity with UUID identifier, requester identity, resource, access level, justification, status, timestamps, and JPA version field.
- Added repository queries that list or retrieve requests by both request ID and requester identity.
- Added validated request-submission DTO, service, response DTO, and REST endpoints.
- Added POST /api/v1/requests, GET /api/v1/requests, and GET /api/v1/requests/{id}.
- Derived requester identity from the authenticated principal; no requester ID or role is accepted from the request body.
- Restricted the initial request endpoints to the REQUESTER role.
- Return 404 when a request does not belong to the authenticated requester.
- Added integration tests for creation and retrieval, invalid input, cross-user access isolation, and role restrictions.

### Design decisions

- Use a modular monolith and PostgreSQL as the initial persistent store.
- Keep request creation synchronous and transactional; no queue is needed for this first workflow.
- Use UUID request identifiers.
- Keep status as an enum persisted by name. The only initial state is PENDING_APPROVAL; subsequent transitions will be implemented in later slices.
- Use repository-level ownership filtering rather than fetching an arbitrary request and checking ownership only in controller code.
- Hibernate schema update is for local development only. Production schema migration tooling remains a follow-up task.

### Validation

- GitHub Actions run #58 passed Maven verify: 9 tests, 0 failures, 0 errors, 0 skipped.

### Resume point

Implement approval and rejection.

---

## 2026-12-08 — JWT authentication build and tests verified

**Type:** CI validation and compile fix

### CI history

- Run #27 failed during compilation because Java inferred a list of SimpleGrantedAuthority where Spring Security's converter required a collection of GrantedAuthority.
- Updated the JWT role converter to type the returned authorities explicitly.
- Run #31 completed successfully for commit 2931038618c63d1cdeb4d86be550fc86d1d4ee16.

### Verified result

- Maven verify: **BUILD SUCCESS**
- Tests run: 5
- Failures: 0
- Errors: 0
- Skipped: 0

### Current limitations

- Local JWT is a development authentication mode only.
- The Entra resource-server profile is prepared but has not been tested against a real tenant token.
- Request persistence and workflow were not part of that earlier verified commit.

### Resume point

Add PostgreSQL persistence and local development configuration, then implement request submission and retrieval using the authenticated principal.

---

## 2026-12-08 — Local JWT authentication and Entra SSO preparation

**Type:** Authentication implementation

- Added Spring Security and OAuth2 Resource Server dependencies.
- Added stateless Bearer-token security configuration.
- Added local-only in-memory users with BCrypt-encoded passwords supplied through environment variables.
- Added local JWT issuance at POST /api/v1/auth/token.
- Added GET /api/v1/auth/me to inspect the authenticated principal and role claims.
- Added a 15-minute local token lifetime and HS256 signing using an environment-supplied Base64 secret.
- Added integration tests for successful login/token use, invalid credentials, and protected-endpoint behavior.
- Added an Entra profile that configures issuer and audience validation for Microsoft-issued JWTs.
- Added authentication/SSO documentation and .env.example.

### Decisions

- Local JWT is a development identity mode only; local accounts are in-memory and not production users.
- Production SSO is intended to use the organization's Microsoft Entra ID tenant.
- For the React frontend, the intended sign-in pattern is MSAL with authorization-code flow and PKCE. The frontend should request an access token for the AccessFlow API.
- Spring Security's resource-server support validates the API access token. AccessFlow must map explicitly assigned Entra app roles or approved group claims to application roles.
- Do not accept ID tokens as API access tokens.
- End-to-end Entra SSO requires authorized tenant/app registration, redirect URI, API scope/audience, and role mapping.

### Validation

- CI run #31 passed Maven verify and all 5 tests.

---

## 2026-12-08 — CI workflow and framework baseline recorded

- Added GitHub Actions Maven verification workflow.
- Selected Java 21 and Spring Boot 4.2.0 as the initial application baseline.

## 2026-12-08 — Spring Boot application skeleton

- Added Maven project descriptor using Java 21 and Spring Boot 4.2.0.
- Added Spring Boot application entry point and GET /api/v1/health.
- Added an application-context test and health-controller unit test.
- Added .gitignore and local build/run/test instructions.

## 2026-12-08 — MVP requirements baseline

- Added docs/requirements/MVP_REQUIREMENTS.md.
- Defined requester, approver, IT fulfiller, and administrator actors.
- Defined request lifecycle, validation, authorization, audit, consistency, and acceptance criteria.
- Selected a modular monolith for the first complete workflow.
- Deferred Kafka, Redis, AWS, notifications, and separate deployable services until justified by concrete use cases.

## 2026-12-07 — Repository documentation scaffold

- Verified repository sreelekha-22/accessflow, default branch main, and write access.
- Added AGENTS.md, PROJECT_STATUS.md, IMPLEMENTATION_LOG.md, and README.md.
- Established GitHub as the source of truth for code and implementation progress.
