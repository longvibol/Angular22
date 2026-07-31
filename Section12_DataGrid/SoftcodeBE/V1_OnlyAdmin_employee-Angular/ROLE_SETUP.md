# Keycloak role setup for this Angular client

The Angular application uses Direct Access Grants and reads the access token locally.
It expects the administrator role in one of these claims, in this order:

1. `resource_access.employee-api.roles`
2. `realm_access.roles`
3. A custom top-level `roles` or `authorities` claim

The normal and preferred token shape is:

```json
{
  "resource_access": {
    "employee-api": {
      "roles": ["EMPLOYEE_ADMIN"]
    }
  }
}
```

## Required Keycloak settings

For `Clients > employee-web`:

- Client authentication: Off
- Standard flow: On
- Direct access grants: On
- Web origins: `http://localhost:4200`
- Assign the `roles` client scope to `employee-web`
- Assign `employee-api-audience` to `employee-web`
- Keep `Full scope allowed` enabled, or explicitly add `employee-api/EMPLOYEE_ADMIN`
  under the role scope mappings for `employee-web`

For `Users > vibol > Role mapping`, assign:

- Client: `employee-api`
- Role: `EMPLOYEE_ADMIN`

After changing a role, clear browser session storage and sign in again. The role is
embedded in the access token, so an old token does not change automatically.

To inspect what the application received, open the browser console after a rejected
login. It prints role locations only; it does not print the token.
