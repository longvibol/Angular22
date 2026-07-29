# Employee Directory — Keycloak Authentication Upgrade

This package is an integration overlay for the existing Spring Boot employee-directory project.

## Included

- Spring Security OAuth2 Resource Server configuration
- Keycloak realm with reader/admin roles
- Docker Compose for Keycloak and PostgreSQL
- CORS configuration
- Angular `keycloak-js` service and HTTP interceptor examples
- Maven dependency snippet
- Environment examples

## Security model

1. Angular redirects the user to Keycloak.
2. Keycloak authenticates the user with Authorization Code Flow + PKCE.
3. Angular receives a short-lived access token.
4. The HTTP interceptor sends `Authorization: Bearer <token>`.
5. Spring Boot validates the JWT issuer, signature, timestamps, and audience.
6. Spring Security maps Keycloak roles to application permissions.

No username, password, client secret, or signing key is stored in Angular.

## Apply to the backend

Copy:

- `backend/src/main/java/com/company/employees/config/SecurityConfig.java`
- `backend/src/main/java/com/company/employees/config/CorsConfig.java`

into the matching source paths in your project.

Merge:

- `backend/application-keycloak.yml` into your existing `application.yml`
- `backend/pom-dependencies.xml` into your existing `pom.xml`
- `docker/compose-keycloak.yml` into your existing `compose.yml`

Keep your current datasource, JPA, Flyway, controller, service, and repository settings.

## Start Keycloak locally

From the extracted package:

```bash
cd docker
cp .env.example .env
docker compose -f compose-keycloak.yml up -d
```

Keycloak:

- URL: `http://localhost:8180`
- Admin console: `http://localhost:8180/admin`
- Realm: `employee-directory`

Change every example password before sharing or deploying this setup.

## Test users

The realm import creates temporary development users:

- `reader` / `reader-change-me`
- `employee-admin` / `admin-change-me`

Keycloak asks them to change their password on first login.

## Run Spring Boot locally

Set:

```bash
export KEYCLOAK_ISSUER_URI=http://localhost:8180/realms/employee-directory
export KEYCLOAK_AUDIENCE=employee-api
export CORS_ALLOWED_ORIGINS=http://localhost:4200
```

Then run your application normally.

## Apply to Angular

Install:

```bash
npm install keycloak-js
```

Copy the files under `angular/src/app/core/auth` into your Angular application and merge the provided `app.config.example.ts`.

Update your environment:

```ts
export const environment = {
  production: false,
  apiUrl: 'http://localhost:8080',
  keycloak: {
    url: 'http://localhost:8180',
    realm: 'employee-directory',
    clientId: 'employee-web'
  }
};
```

Your business services then call the API normally. The interceptor attaches the access token.

## Production checklist

- Run Keycloak with `start`, not `start-dev`.
- Use HTTPS for Angular, Keycloak, and the API.
- Use one stable Keycloak hostname.
- Store database and bootstrap credentials in deployment secrets.
- Do not import development users into production.
- Restrict redirect URIs and web origins to exact production URLs.
- Back up the Keycloak database.
- Configure SMTP, password policy, brute-force protection, and MFA.
- Use short access-token lifetimes.
- Review role assignments regularly.
