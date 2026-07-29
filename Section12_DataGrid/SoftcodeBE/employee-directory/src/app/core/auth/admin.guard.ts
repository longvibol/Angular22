import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { KeycloakService } from './keycloak.service';

export const adminGuard: CanActivateFn = () => {
  const keycloak = inject(KeycloakService);
  const router = inject(Router);
  if (!keycloak.isAuthenticated()) { void keycloak.login(); return false; }
  return keycloak.hasRealmRole('EMPLOYEE_ADMIN') ? true : router.createUrlTree(['/employees']);
};
