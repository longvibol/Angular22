export const environment = {
  production: true,
  apiUrl: 'https://api.example.com',

  keycloak: {
    url: 'https://auth.example.com',
    realm: 'employee-directory',
    clientId: 'employee-web',
    apiClientId: 'employee-api',
    requiredAdminRole: 'EMPLOYEE_ADMIN',
    scopes: ['openid', 'profile', 'email', 'roles', 'employee-api-audience'],
  },
};
