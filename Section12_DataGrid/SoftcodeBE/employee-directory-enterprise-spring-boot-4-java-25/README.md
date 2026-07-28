# Employee Directory Enterprise

Spring Boot 4 / Java 25 replacement for the supplied employee-directory sample. It imports all 100 supplied employee records on first startup and exposes a secured, pageable REST API.

## Architecture

Package-by-feature layers: API DTO/controller, transactional service, JPA domain/repository, configuration, and RFC 9457-style problem responses. PostgreSQL is the production database; Flyway owns the schema. Optimistic locking protects concurrent updates.

## Run

Requirements: JDK 25 and Maven 3.9+.

```bash
cp .env.example .env
docker compose up --build
```

The included Dockerfile expects Maven Wrapper files. Generate them once with `mvn wrapper:wrapper`, or run locally with:

```bash
mvn spring-boot:run
```

Default local credentials (change immediately): `admin/change-me` and `viewer/change-me`.

## API

```text
GET    /api/v1/employees
GET    /api/v1/employees/{id}
POST   /api/v1/employees                   ADMIN
PUT    /api/v1/employees/{id}              ADMIN
PATCH  /api/v1/employees/{id}/status       ADMIN
DELETE /api/v1/employees/{id}              ADMIN
GET    /api/v1/employees/metadata/departments
GET    /api/v1/employees/metadata/locations
GET    /api/v1/employees/statistics
GET    /actuator/health
```

Search parameters include `q`, `department`, `location`, `status`, `minSalary`, `maxSalary`, `joinedFrom`, `joinedTo`, `page`, `size`, and repeated `sort` values.

Example:

```bash
curl -u viewer:change-me 'http://localhost:8080/api/v1/employees?department=Engineering&status=active&page=0&size=20&sort=salary,desc'
```

## Production checklist

Replace in-memory Basic Auth with the organization’s OIDC/OAuth2 identity provider, move secrets to a secret manager, restrict actuator exposure, enable TLS at the ingress, add centralized logs/traces, configure backups, and run database migrations in the release pipeline.
