# AccessFlow — MVP Requirements

**Status:** Workflow baseline for implementation; not evidence of production deployment.  
**Version:** 0.3  
**Date:** 2026-12-16

## 1. Purpose

Provide an internal workflow for employees to request access to an internal system/resource, obtain an approval decision, and track IT fulfillment. Important state changes must be traceable.

## 2. Actors

| Actor | Responsibility |
|---|---|
| Requester | Creates requests, views own requests, cancels eligible pending requests |
| Approver | Reviews pending requests and approves or rejects them |
| IT fulfiller | Fulfills approved requests and records completion |
| Administrator | Maintains system/resource options and operational configuration |

These are application roles. Production SSO is intended to use Microsoft Entra ID app roles.

## 3. Core request data

Unique ID, requester identity, target resource, access level, business justification, current status, submission/update timestamps, reviewer identity and decision timestamp, rejection reason, and fulfillment metadata.

Never store passwords, access tokens, private keys, or credentials in a request.

## 4. Workflow

1. Requester submits a validated request; the system creates it as PENDING_APPROVAL.
2. Approver views the pending queue.
3. Approver approves it (APPROVED) or rejects it (REJECTED) with a mandatory reason.
4. Requester may cancel their own request only while PENDING_APPROVAL (CANCELLED).
5. IT fulfiller marks an APPROVED request fulfilled (FULFILLED).
6. Each successful state transition creates an append-only audit entry in the same transaction.

## 5. State machine

| Current state | Action | Next state | Actor |
|---|---|---|---|
| — | Submit | PENDING_APPROVAL | REQUESTER |
| PENDING_APPROVAL | Approve | APPROVED | APPROVER |
| PENDING_APPROVAL | Reject with reason | REJECTED | APPROVER |
| PENDING_APPROVAL | Cancel own request | CANCELLED | REQUESTER owner |
| APPROVED | Mark fulfilled | FULFILLED | IT_FULFILLER |

All other transitions must be rejected. Rejected, cancelled, and fulfilled requests cannot be transitioned again in this MVP.

## 6. Validation and authorization

- Target resource, access level, and meaningful business justification are required and length-bounded.
- Requester identity and role come from the authenticated principal/token, never the body.
- Only a requester can view their own requests.
- Only an approver can view the pending queue and approve/reject a pending request.
- Rejection requires a non-blank reason no longer than 500 characters.
- Only the IT fulfiller role can fulfill an approved request.
- Backend authorization is mandatory; frontend controls are not security boundaries.
- Current state must be checked during each transition.
- Optimistic concurrency must prevent silent lost updates; a two-transaction approval-versus-rejection integration test verifies that only one concurrent decision commits.
- Production uses Entra-issued API access tokens, not ID tokens.

## 7. Audit

Record request ID, action, previous/resulting status, actor identity and role, timestamp, and optional reason/fulfillment reference. Audit records are append-only through normal application paths. State change and audit record must commit or roll back together.

## 8. Error and consistency behavior

- Invalid input: 400.
- Missing resource: 404.
- Unauthenticated/unauthorized: 401/403.
- Invalid state transition or concurrent modification: 409.
- A duplicate decision must not apply a second transition.
- State transition and audit persistence must be atomic.
- Idempotency keys can be added if retries from external clients require them.

## 9. Initial technical direction

Java 21, Spring Boot 4.2.0, Maven, Spring MVC, Spring Security, modular monolith, PostgreSQL/JPA, and Flyway migrations with Hibernate schema validation. H2 is used for integration tests; CI also verifies fresh PostgreSQL 16.16 migrations and baselining a pre-Flyway schema at version 1 before applying V2. Rehearse the adoption procedure against a real backup before production use. Kafka, Redis, AWS, notifications, and separate deployables are deferred until justified.

## 10. Explicit non-goals

HR/directory sync, automatic manager discovery, integration that actually grants/revokes permissions in target systems, multi-level approval chains, SLA escalation, notifications, Kafka event distribution, Redis caching, AWS deployment, and full IAM governance are not part of the initial MVP.

## 11. Implementation status (2026-12-16)

Implemented in source:
- Local JWT authentication and role claims.
- PostgreSQL/JPA request persistence and H2 tests.
- Request submission and requester-scoped retrieval.
- Approver pending queue.
- Approve/reject endpoints with role checks, rejection reason validation, state checks, and JPA optimistic versioning.
- Requester cancellation of own pending requests.
- IT fulfiller queue and fulfillment of approved requests.
- Application-level append-only audit entries for submit/approve/reject/cancel/fulfill, persisted transactionally.

CI:
- Requester workflow passed GitHub Actions run #58 (9 tests, no failures).
- Approver workflow passed GitHub Actions run #81: 15 tests, 0 failures, 0 errors, 0 skipped.

Implemented and CI-verified:
- Requester cancellation.
- IT fulfillment.
- Transactional application-level append-only audit records.

GitHub Actions run #101 passed Maven verify: 23 tests, 0 failures, 0 errors, 0 skipped.

Still not implemented:
- Entra tenant/MSAL integration.
