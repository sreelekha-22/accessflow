# AccessFlow

AccessFlow is an internal IT access-request-management application. Its purpose is to provide a structured workflow for requesting access to internal systems, reviewing and approving requests, tracking fulfillment, and maintaining an auditable history.

> **Repository status:** Documentation scaffold initialized. Application source code and executable workflows have not yet been implemented in this repository.

## Project goals

- Allow an employee to submit an access request for a system or resource.
- Route requests through the appropriate review and approval process.
- Track request status and fulfillment.
- Enforce authorization at the API and application layers.
- Maintain an audit trail for important actions and state changes.
- Handle operational failures, retries, duplicate submissions, and concurrent updates safely.

These are project goals, not a claim that the features are already implemented. The exact requirements and workflow will be confirmed during implementation.

## Technology direction

The intended technical direction discussed for this project includes:

- Java and Spring Boot
- Service-oriented / microservice architecture where justified by requirements
- Apache Kafka for asynchronous events where appropriate
- Redis for carefully selected caching or coordination use cases
- AWS services for deployment and supporting infrastructure

Exact versions, service boundaries, AWS components, persistence technology, and deployment choices must be confirmed and documented before they are treated as implementation facts. Avoid introducing infrastructure or complexity without a concrete requirement.

## Repository guide

| File | Purpose |
|---|---|
| `AGENTS.md` | Persistent implementation instructions and engineering standards |
| `PROJECT_STATUS.md` | Current phase, verified progress, open work, and next task |
| `IMPLEMENTATION_LOG.md` | Chronological implementation decisions, validation, and milestones |
| `README.md` | Project overview and eventual build/run instructions |

## Working on the project

1. Read `AGENTS.md`, `PROJECT_STATUS.md`, and the latest entries in `IMPLEMENTATION_LOG.md`.
2. Inspect the actual source tree, tests, configuration, and recent commits.
3. Continue from the next incomplete task; do not restart or duplicate completed work.
4. Run the relevant checks and record their actual results.
5. Update the status and implementation log with every meaningful milestone.

## Build and run

Build and run instructions will be added once the application framework, module structure, and executable application have been created. Do not treat this documentation-only initial commit as a runnable application.
