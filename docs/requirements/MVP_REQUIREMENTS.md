# AccessFlow — MVP Requirements

**Status:** Designed baseline for implementation; not evidence of an existing production workflow.  
**Version:** 0.1  
**Date:** 2026-12-08

## 1. Purpose

Provide an internal workflow for employees to request access to an internal system or resource, obtain an approval decision, and track IT fulfillment. Important state changes must be traceable.

This is a deliberately limited first vertical slice. It is not intended to reproduce every enterprise IAM capability.

## 2. Actors

| Actor | Responsibility |
|---|---|
| Requester | Creates a request and views their own requests |
| Approver | Reviews requests assigned to them and approves or rejects them |
| IT fulfiller | Fulfills approved requests and records completion |
| Administrator | Maintains system/resource options and manages operational configuration |

For the initial implementation, these are application roles. Enterprise SSO, HR directory integration, and automatic manager discovery are out of scope until separately specified.

## 3. Core request data

A request should capture:

- Unique request identifier
- Requester identity
- Target system/resource
- Requested access level
- Business justification
- Submission timestamp
- Current status
- Approver identity and decision metadata when reviewed
- Fulfillment metadata when completed
- Created/updated timestamps

Do not store passwords, access tokens, private keys, or other credentials in a request.

## 4. MVP workflow

1. An authenticated requester submits a request with a target resource, access level, and business justification.
2. The system validates the input and creates the request in PENDING_APPROVAL.
3. An authorized approver reviews the request.
4. The approver either approves it, moving it to APPROVED, or rejects it with a mandatory reason, moving it to REJECTED.
5. An authorized IT fulfiller can fulfill an APPROVED request, recording who fulfilled it and when. The request moves to FULFILLED.
6. A requester may cancel their own request while it is still PENDING_APPROVAL, moving it to CANCELLED.
7. Each successful state transition creates an audit entry.

## 5. State machine

| Current state | Action | Next state | Actor |
|---|---|---|---|
| — | Submit | PENDING_APPROVAL | Requester |
| PENDING_APPROVAL | Approve | APPROVED | Approver |
| PENDING_APPROVAL | Reject | REJECTED | Approver |
| PENDING_APPROVAL | Cancel | CANCELLED | Requester who owns request |
| APPROVED | Mark fulfilled | FULFILLED | IT fulfiller |

All other transitions must be rejected. Rejected, cancelled, and fulfilled requests cannot be approved or fulfilled again through the MVP workflow.

## 6. Validation and authorization rules

- Target resource, access level, and business justification are required.
- Business justification must contain meaningful non-whitespace text and have a bounded maximum length.
- Only the requester may cancel their own pending request.
- Only an approver may approve or reject a pending request.
- Only an IT fulfiller may mark an approved request fulfilled.
- Rejection requires a non-blank reason.
- Fulfillment requires a completion note or reference.
- A caller must not gain authority by submitting a role or requester ID in the request body.
- Local development authentication uses short-lived JWT access tokens issued by the local profile; local users are in-memory only and are not production identities.
- Production authentication is intended to use Microsoft Entra ID SSO. The API must validate Entra-issued access tokens for the AccessFlow API and map explicitly assigned app roles or approved group claims to application roles.
- The API must not accept an ID token as an API access token.
- Authorization must be enforced by the backend, not only by UI controls.
- A request's current state must be checked as part of the state-changing operation.

## 7. Audit requirements

Record request identifier, action/transition, previous and resulting status, actor identifier and role, timestamp, and optional reason or fulfillment reference. Audit entries are append-only through the normal application workflow; ordinary users must not be able to edit or delete them.

## 8. Error and consistency behavior

- Invalid input returns a client error with field-level details where practical.
- Missing requests return not found.
- Unauthorized actions return forbidden (or unauthenticated where no valid identity is present).
- Invalid state transitions return a conflict response.
- State change and corresponding audit record must succeed or fail together.
- Concurrent attempts to act on the same request must not silently overwrite one another.
- Retrying a state-changing request must not create duplicate audit entries or apply the same transition twice. A dedicated idempotency-key contract can be added if external clients or asynchronous retries require it.

## 9. Notifications and asynchronous processing

Notifications are not required for the first vertical slice. The application should keep state changes and audit persistence reliable first. Kafka is not a prerequisite for the initial request/approval/fulfillment workflow.

## 10. Initial technical direction

Selected application baseline:

- Java 21
- Spring Boot 4.2.0
- Maven
- Spring MVC
- Modular monolith for the first complete workflow
- PostgreSQL with Spring Data JPA configured for local development; production migrations pending
- Automated tests for request validation, persistence, retrieval, requester ownership, and role authorization

Redis, Kafka, AWS services, and separate deployable services are deferred until justified by a concrete requirement.

## 11. Explicit non-goals for the MVP

- Enterprise SSO / OAuth provider integration
- HR or directory synchronization
- Automatic manager/approver discovery
- Integration with real target systems to grant/revoke permissions
- Multi-level or policy-driven approval chains
- SLA escalation and reminders
- Email, chat, or push notifications
- Kafka-based event distribution
- Redis caching or distributed locking
- AWS deployment and Bedrock integration
- Full IAM governance, access certification, or periodic recertification

These may become later extensions, but are not implemented or committed scope yet.

## 12. Acceptance criteria for the first vertical slice

Implementation note (2026-12-08): request submission and requester-scoped retrieval have been added to the repository. The current GitHub Actions run must pass before this slice is marked CI-verified.

- The application can be built and started locally.
- A request can be submitted with valid data and persisted.
- Invalid request data is rejected.
- A request can be retrieved with its status.
- A request starts in PENDING_APPROVAL.
- Automated tests cover successful submission, validation failures, and retrieval.
- The repository documents exact run and test commands.

Approval, rejection, fulfillment, role enforcement, and audit behavior are subsequent milestones after the first slice is working.
