# AccessFlow — Implementation Log

Add new entries at the top. Preserve historical entries.

---

## 2026-12-08 — JWT authentication build and tests verified

**Type:** CI validation and compile fix

### CI history

- Run #27 failed during compilation because Java inferred a list of `SimpleGrantedAuthority` where Spring Security's converter required a collection of `GrantedAuthority`.
- Updated the JWT role converter to type the returned authorities explicitly.
- Run #31 completed successfully for commit `2931038618c63d1cdeb4d86be550fc86d1d4ee16`.

### Verified result

- Maven `verify`: **BUILD SUCCESS**
- Tests run: 5
- Failures: 0
- Errors: 0
- Skipped: 0
- Test coverage includes application-context startup, health-controller response, successful JWT login and token use, invalid credentials, and rejection of a protected request without a token.

### Current limitations

- Local JWT is a development authentication mode only.
- The Entra resource-server profile is prepared but has not been tested against a real tenant token.
- No request persistence or access-request workflow has been implemented yet.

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
- Spring Security's resource-server support validates the API access token. AccessFlow must map explicitly assigned Entra app roles or approved group claims to its own authorities.
- Do not accept ID tokens as API access tokens.
- End-to-end Entra SSO requires authorized tenant/app registration, redirect URI, API scope/audience, and role mapping.

### Validation

- Source and test files were committed.
- Official Spring Security and Microsoft identity-platform documentation was checked.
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
