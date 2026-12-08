# AccessFlow

AccessFlow is an internal IT access-request-management application. Its purpose is to provide a structured workflow for requesting access to internal systems, reviewing and approving requests, tracking fulfillment, and maintaining an auditable history.

> **Repository status:** MVP requirements documented. The application skeleton and executable workflows are the next implementation milestones.

## MVP workflow

An employee submits an access request, an authorized approver approves or rejects it, and an IT fulfiller records completion of an approved request. A requester may cancel a request while it is awaiting approval. Successful state transitions are intended to have an audit record.

See [MVP requirements](docs/requirements/MVP_REQUIREMENTS.md) for actors, fields, state transitions, validation, authorization, consistency expectations, and acceptance criteria.

## Technology direction

The initial implementation is planned as a Java 21 / Spring Boot / Maven modular monolith with PostgreSQL persistence. Exact dependency versions and configuration will be established in the application skeleton.

Kafka, Redis, AWS integrations, notifications, and separate deployable services are deferred until concrete use cases justify them. They are not currently implemented.

## Repository guide

| File | Purpose |
|---|---|
| `AGENTS.md` | Persistent implementation instructions and engineering standards |
| `PROJECT_STATUS.md` | Current phase, verified progress, open work, and next task |
| `IMPLEMENTATION_LOG.md` | Chronological implementation decisions, validation, and milestones |
| `docs/requirements/MVP_REQUIREMENTS.md` | MVP workflow and acceptance criteria |
| `README.md` | Project overview and build/run guidance |

## Working on the project

1. Read `AGENTS.md`, `PROJECT_STATUS.md`, and the latest entries in `IMPLEMENTATION_LOG.md`.
2. Inspect the actual source tree, tests, build files, configuration, and recent commits.
3. Continue from the next incomplete task; do not restart or duplicate completed work.
4. Run the relevant checks and record their actual results.
5. Update the status and implementation log with every meaningful milestone.

## Build and run

Build and run commands will be added after the application skeleton is created and verified.
