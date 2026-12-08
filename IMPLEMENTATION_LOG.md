# AccessFlow — Implementation Log

Add new entries at the top. Preserve historical entries.

---

## 2026-12-08 — Local JWT authentication and Entra SSO preparation

**Type:** Authentication implementation

### Changes

- Added Spring Security and OAuth2 Resource Server dependencies.
- Added stateless Bearer-token security configuration.
- Added local-only in-memory users with BCrypt-encoded passwords supplied through environment variables.
- Added local JWT issuance at POST /api/v1/auth/token.
- Added GET /api/v1/auth/me to inspect the authenticated principal and role claims.
- Added a 15-minute local token lifetime and HS256 signing using a Base64 secret supplied through the environment.
- Added integration tests for successful login/token use, invalid credentials, and protected-endpoint behavior.
- Added an Entra profile that configures issuer and audience validation for Microsoft-issued JWTs.
- Added docs/security/AUTHENTICATION_AND_SSO.md and .env.example.

### Decisions

- Local JWT is a development identity mode only; local accounts are in-memory and not production users.
- Production SSO is intended to use the organization's Microsoft Entra ID tenant.
- For the React frontend, the intended sign-in pattern is MSAL with authorization-code flow and PKCE. The frontend should request an access token for the AccessFlow API.
- Spring Security's resource-server support validates the API access token. AccessFlow must map only explicitly assigned Entra app roles or approved group claims to its own authorities.
- Do not accept ID tokens as API access tokens.
- End-to-end Entra SSO requires authorized tenant/app registration, redirect URI, API scope/audience, and role mapping.

### Validation

- Source and test files were committed.
- Official Spring Security and Microsoft identity-platform documentation was checked for the resource-server and OIDC configuration approach.
- Maven is not available in the current shell, and the GitHub Actions run has not yet been verified. Compilation and tests remain **unverified**.

### Resume point

Verify the security implementation in CI and fix any compilation/test failures before implementing request persistence.

---

## 2026-12-08 — CI workflow and framework baseline recorded

**Type:** Build and project configuration

- Added GitHub Actions Maven verification workflow.
- Selected Java 21 and Spring Boot 4.2.0 as the initial application baseline.
- Java 21 is available, but Maven is not installed in the current shell.
- Build and tests remain unverified.

---

## 2026-12-08 — Spring Boot application skeleton

**Type:** Initial application code

- Added Maven project descriptor using Java 21 and Spring Boot 4.2.0.
- Added Spring Boot application entry point and GET /api/v1/health.
- Added an application-context test and health-controller unit test.
- Added .gitignore and local build/run/test instructions.

No build or test was executed; no passing build is claimed.

---

## 2026-12-08 — MVP requirements baseline

**Type:** Requirements and workflow design

- Added docs/requirements/MVP_REQUIREMENTS.md.
- Defined requester, approver, IT fulfiller, and administrator actors.
- Defined request lifecycle, validation, authorization, audit, consistency, and acceptance criteria.
- Selected a modular monolith for the first complete workflow.
- Deferred Kafka, Redis, AWS, notifications, and separate deployable services until justified by concrete use cases.

---

## 2026-12-07 — Repository documentation scaffold

**Type:** Repository initialization

- Verified repository sreelekha-22/accessflow, default branch main, and write access.
- Added AGENTS.md, PROJECT_STATUS.md, IMPLEMENTATION_LOG.md, and README.md.
- Established GitHub as the source of truth for code and implementation progress.
