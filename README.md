# AccessFlow

AccessFlow is an internal IT access-request-management application. Its MVP workflow is documented in [MVP requirements](docs/requirements/MVP_REQUIREMENTS.md).

## Current implementation

The repository contains an initial Java 21 / Spring Boot 4.2.0 application skeleton and a basic health endpoint. The access-request workflow, persistence, authentication, approval, fulfillment, and audit history are not implemented yet.

## Technology

- Java 21
- Spring Boot 4.2.0
- Maven
- Spring MVC
- Bean Validation (dependency included; request validation will be added with the request API)

The first implementation is a modular monolith. PostgreSQL, Kafka, Redis, and AWS integrations will be introduced only when their use cases are implemented and tested.

## Run locally

Prerequisites:
- JDK 21
- Maven 3.6.3 or later

Start the application:

```bash
mvn spring-boot:run
```

Check the health endpoint:

```bash
curl http://localhost:8080/api/v1/health
```

Expected response:

```json
{
  "application": "AccessFlow",
  "status": "UP"
}
```

Run tests:

```bash
mvn test
```

## Repository workflow

Read [AGENTS.md](AGENTS.md), [PROJECT_STATUS.md](PROJECT_STATUS.md), and [IMPLEMENTATION_LOG.md](IMPLEMENTATION_LOG.md) before continuing implementation. GitHub is the source of truth for code and implementation progress.
