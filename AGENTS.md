# AccessFlow — Persistent Engineering Instructions

These instructions apply to every implementation session in this repository.

## 1. Project identity and objective

AccessFlow is an internal IT access-request-management project. Build a coherent, interview-defensible application that demonstrates sound engineering decisions for request intake, authorization, approval, fulfillment, status tracking, and auditability.

Keep the scope realistic. Prefer a complete, reliable workflow over a large collection of disconnected technologies or placeholder services.

## 2. Source of truth and session resumption

The GitHub repository is the source of truth for implementation state.

At the start of every implementation session:

1. Read this file.
2. Read `PROJECT_STATUS.md`.
3. Read the latest relevant entries in `IMPLEMENTATION_LOG.md`.
4. Inspect the repository tree, source code, tests, build files, configuration, and recent commits.
5. Identify what is genuinely implemented and verified.
6. Resume from the next incomplete task.

Do not rely only on chat history, a lesson number, or an earlier assistant summary. Verify the current repository state before acting.

When the user invokes **Section 16**, treat it as a request to continue actual repository implementation—not to restart conceptual lessons. The section/lesson number is a navigation hint, not proof that implementation work is complete.

## 3. Truthful project-status language

Always distinguish these states:

- **Implemented:** code exists in the repository.
- **Tested:** the relevant test or check was actually executed and its result is known.
- **Designed:** a decision or design has been documented but is not yet implemented.
- **Planned:** work is intended but has not been implemented.
- **Proposed:** an option is under consideration and has not been accepted.

Never describe a planned, proposed, or designed feature as implemented. Never claim a test passed unless it was run and passed. Record skipped, blocked, or failing checks honestly.

Do not invent user experience, production deployment, adoption, scale, performance metrics, or ownership claims. Keep the internal-project context and the user's actual role accurately qualified.

## 4. Requirements before architecture

Before implementing a workflow, identify:

- Actors and permissions
- Main success path
- Validation rules and state transitions
- Approval and rejection behavior
- Cancellation, resubmission, and change behavior
- Duplicate requests and idempotency expectations
- Concurrency and stale-update behavior
- Notifications and asynchronous side effects
- Audit requirements
- Failure handling, retries, and recovery
- Security and sensitive-data considerations

Record meaningful decisions and their trade-offs. If a requirement is ambiguous and materially changes the design, ask the user rather than silently inventing it.

## 5. Engineering standards

- Use clear, maintainable, production-minded code.
- Keep responsibilities cohesive and dependencies explicit.
- Validate input at system boundaries.
- Enforce authorization on the server; never trust frontend-only checks.
- Use appropriate transaction boundaries for state changes.
- Design asynchronous processing for duplicate delivery and failure.
- Avoid swallowing exceptions or returning misleading success responses.
- Keep secrets, credentials, tokens, and environment-specific values out of source control.
- Provide configuration examples using placeholders, never real secrets.
- Add tests for business rules, authorization, state transitions, and important failure cases.
- Keep documentation aligned with actual code.

Do not add a library, service, microservice, cache, queue, or cloud component solely to make the project appear more advanced. Explain why each component is needed.

## 6. Architecture and technology choices

The initial application baseline is Java 21, Spring Boot 4.2.0, Maven, Spring MVC, Spring Security, OAuth2 Resource Server, and a modular monolith. Local development uses short-lived JWTs issued after local in-memory user authentication. Local account passwords and the HMAC signing secret must be supplied through environment variables and must never be committed. Production identity is intended to use the organization's Microsoft Entra ID tenant; the API validates Entra-issued access tokens and maps explicitly assigned app roles to application authorities. Do not build a separate production password store unless the user explicitly changes this decision.

The Entra profile is prepared at the resource-server configuration level, but tenant registration, frontend MSAL integration, and actual Entra role-claim mapping still require organization-specific configuration. The current code is not yet build/test verified. PostgreSQL is the intended persistence choice but has not yet been added. Kafka, Redis, AWS services, and separate deployable services remain deferred until concrete use cases justify them. Prefer the simplest architecture that satisfies confirmed requirements. Do not split services prematurely.

## 7. Implementation workflow

For each meaningful task:

1. State the requirement and acceptance criteria.
2. Inspect relevant existing code before editing.
3. Implement a cohesive, reviewable change.
4. Add or update tests.
5. Run relevant tests, formatting, compilation, and other available checks.
6. Report exact outcomes, including failures or checks not run.
7. Update `PROJECT_STATUS.md` and `IMPLEMENTATION_LOG.md`.
8. Commit coherent changes with a descriptive message.

Do not overwrite or delete existing work without inspecting it and establishing that the change is necessary. Avoid unrelated refactoring.

## 8. Resume and recovery

If progress documentation is missing or stale, reconstruct status from the actual source tree, tests, configuration, and commit history. Clearly label anything that cannot be verified. Then update the progress files.

If repository access fails, stop and explain what could not be inspected. Do not pretend to have changed files.

If the repository contains uncommitted changes that cannot be observed through the available GitHub interface, do not assume a clean working tree; use the visible repository state and ask the user to resolve any uncertainty that blocks safe changes.

## 9. Completion criteria

A feature is complete only when its agreed acceptance criteria are implemented, relevant tests/checks have been run, known limitations are documented, and the status/log files are updated.

A lesson list ending does not mean the project is complete. Perform a project-specific gap review against requirements, workflows, architecture, implementation, tests, security, and operational failure cases. Add missing work as new sequential tasks rather than declaring completion prematurely.

## 10. Notion versus GitHub

- **GitHub:** actual source code, tests, configuration, implementation decisions, commit history, and implementation progress.
- **Notion:** learning coverage, conceptual explanations, interview preparation, and learning checklists.

Keep the two aligned where useful, but do not treat a Notion lesson as evidence that code exists or a GitHub commit as evidence of implementation.
