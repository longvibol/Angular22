# Employee Directory Enterprise

Spring Boot 4 / Java 25 employee directory API secured by Keycloak. PostgreSQL
stores employee records; Flyway owns the schema.

## Requirements

- JDK 25
- Maven 3.9+
- PostgreSQL 17+
- Keycloak 26.7+

## Keycloak setup

The API is both an OAuth2 resource server and a Keycloak Admin REST API client.

1. In the `employee-directory` realm, create a confidential client named
   `employee-admin-service`.
2. Enable **Client authentication** and **Service accounts roles**.
3. Under **Service account roles**, assign these roles from the
   `realm-management` client:
   - `manage-users`
   - `view-realm`
4. Create realm roles `EMPLOYEE_READER` and `EMPLOYEE_ADMIN`.
5. Configure the `employee-api` audience mapper for access tokens used to call
   this API.
6. Copy `.env.example` to `.env` and set
   `KEYCLOAK_ADMIN_CLIENT_SECRET`.

The service account needs `manage-users` to create users, set passwords,
assign realm roles, and clean up a newly created user if password or role setup
fails. `view-realm` permits reading realm role representations before assigning
them.

## Run

```bash
cp .env.example .env
docker compose up --build
```

Or run locally:

```bash
export KEYCLOAK_ADMIN_CLIENT_SECRET="your-service-account-secret"
./mvnw spring-boot:run
```

## Excel user import

The first sheet must contain this header row:

| username | email | firstName | lastName | password | temporaryPassword | role |
|---|---|---|---|---|---|---|
| alice | alice@example.com | Alice | Smith | ChangeMe123! | true | EMPLOYEE_READER |

Required headers are `username`, `email`, `firstName`, `lastName`, `password`,
and `role`. `temporaryPassword` is optional and defaults to `true`. Header
matching ignores case, spaces, hyphens, and underscores.

Format username, email, and password cells as **Text**. Passwords must contain
12–128 characters. Supported roles are `EMPLOYEE_READER` and
`EMPLOYEE_ADMIN`.

Upload the file with an access token belonging to an `EMPLOYEE_ADMIN`:

```bash
curl -X POST "http://localhost:8080/api/admin/users/import" \
  -H "Authorization: Bearer $ACCESS_TOKEN" \
  -F "file=@users.xlsx"
```

The response reports every non-empty row as `CREATED`, `SKIPPED`, or `FAILED`:

```json
{
  "totalRows": 2,
  "created": 1,
  "skipped": 1,
  "failed": 0,
  "results": [
    {
      "rowNumber": 2,
      "username": "alice",
      "status": "CREATED",
      "userId": "3f2d2b7a-..."
    },
    {
      "rowNumber": 3,
      "username": "alice",
      "status": "SKIPPED",
      "message": "Duplicate username in this Excel file"
    }
  ]
}
```

The default limits are 5 MB per file and 1,000 non-empty rows. Configure them
with `USER_IMPORT_MAX_FILE_SIZE`, `USER_IMPORT_MAX_REQUEST_SIZE`, and
`KEYCLOAK_MAX_IMPORT_ROWS`.

## API

```text
GET    /employees
GET    /employees/{id}
GET    /employees/stats
GET    /employees/export
POST   /employees                              EMPLOYEE_ADMIN
PUT    /employees/{id}                         EMPLOYEE_ADMIN
DELETE /employees/{id}                         EMPLOYEE_ADMIN
POST   /api/admin/users                        EMPLOYEE_ADMIN
POST   /api/admin/users/import                 EMPLOYEE_ADMIN
GET    /actuator/health
```

## Production checklist

- Store `KEYCLOAK_ADMIN_CLIENT_SECRET` in a secret manager.
- Use HTTPS between this service and Keycloak.
- Keep temporary passwords out of logs and delete import files after use.
- Test an import with a few rows before uploading a large workbook.
- Restrict actuator exposure, add centralized logs/traces, configure database
  backups, and run migrations in the release pipeline.
