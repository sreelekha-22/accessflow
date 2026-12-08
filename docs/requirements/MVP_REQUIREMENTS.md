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
4. The approver either:
   - approves it, moving it to APPROVED; or
   - rejects it with a mandatory reason, moving it to REJECTED.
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

All other transitions must be rejected. In particular, rejected, cancelled, and fulfilled requests cannot be approved or fulfilled again through the MVP workflow.

## 6. Validation and authorization rules

- Target resource, access level, and business justification are required.
- Business justification must contain meaningful non-whitespace text and have a bounded maximum length.
- Only the requester may cancel their own pending request.
- Only an approver may approve or reject a pending request.
- Only an IT fulfiller may mark an approved request fulfilled.
- Rejection requires a non-blank reason.
- Fulfillment requires a completion note or reference.
- A caller must not gain authority by submitting a role or requester ID in the request body.
- Authorization must be enforced by the backend, not only by UI controls.
- A request's current state must be checked as part of the state-changing operation.

## 7. Audit requirements

Record at least:

- Request identifier
- Action / transition
- Previous and resulting status
- Actor identifier and role
- Timestamp
- Optional reason or fulfillment reference

Audit entries are append-only from the application's normal workflow. Do not expose an API that lets ordinary users edit or delete audit history.

## 8. Error and consistency behavior

- Invalid input returns a client error with field-level details where practical.
- Missing requests return not found.
- Unauthorized actions return forbidden (or unauthenticated where no valid identity is present).
- Invalid state transitions return a conflict response.
- State change and corresponding audit record must succeed or fail together.
- Concurrent attempts to act on the same request must not silently overwrite one another.
- Retrying a state-changing request must not create duplicate audit entries or apply the same transition twice. A dedicated idempotency-key contract can be added if external clients or asynchronous retries require it.

## 9. Notifications and asynchronous processing

Notifications are not required for the first vertical slice. The application should keep state changes and audit persistence reliable first. A later milestone may add event publication and notification delivery after a concrete use case is agreed.

Kafka is therefore not a prerequisite for the initial request/approval/fulfillment workflow.

## 10. Initial technical direction

Proposed initial approach:

- Java 21
- Spring Boot application
- Maven build
- A modular monolith for the first complete workflow
- Relational persistence, with PostgreSQL as the intended database
- Automated tests for validation, transitions, authorization, and persistence

Exact framework/dependency versions and database configuration are to be recorded in the build files when the application skeleton is created. Redis, Kafka, AWS services, and separate microservices are deferred until a justified requirement exists.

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

- The application can be built and started locally.
- A request can be submitted with valid data and persisted.
- Invalid request data is rejected.
- A request can be retrieved with its status.
- A request starts in PENDING_APPROVAL.
- Automated tests cover successful submission, validation failures, and retrieval.
- The repository documents exact run and test commands.

Approval, rejection, fulfillment, role enforcement, and audit behavior are subsequent milestones after the first slice is working.
