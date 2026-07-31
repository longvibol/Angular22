export const environment = {
  production: false,
  apiUrl: 'http://localhost:8080',

  keycloak: {
    url: 'http://localhost:8180',
    realm: 'employee-directory',
    clientId: 'employee-web',
    apiClientId: 'employee-api',

    requiredAdminRole: 'EMPLOYEE_ADMIN',
    requiredUserRole: 'EMPLOYEE_USER',

    allowedRoles: ['EMPLOYEE_ADMIN', 'EMPLOYEE_USER'],

    scopes: ['openid', 'profile', 'email', 'roles', 'employee-api-audience'],
  },
};
