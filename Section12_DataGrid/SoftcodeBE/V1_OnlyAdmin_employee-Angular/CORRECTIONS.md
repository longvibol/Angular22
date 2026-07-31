# Corrections made

- Uses one authentication implementation throughout the application: the custom
  Angular Direct Access Grant service and `TokenStorageService`.
- Reads `EMPLOYEE_ADMIN` from `resource_access.employee-api.roles`.
- Also recognizes explicitly mapped top-level `roles`/`authorities` claims.
- Requests the Keycloak role and API audience client scopes during login.
- Protects both `/employees` and `/admin/users` with authentication and role checks.
- Replaces the unused `keycloak-js` state check in `EmployeeList` with `AuthService`.
- Adds the previously missing `/admin/users` route.
- Adds complete production environment Keycloak settings so production TypeScript
  compilation does not fail.
- Adds safe role diagnostics to the browser console without logging the access token.
- Includes a corrected `keycloak/employee-web-corrected.json` with Direct Access
  Grants enabled for the requested custom Angular login flow.

## Run

Delete any copied `node_modules` directory and install dependencies on your own OS:

```bash
npm install
npm start
```

The original archive contained Windows-native esbuild packages. Reusing that
`node_modules` directory on Linux or another OS causes an esbuild platform error.
