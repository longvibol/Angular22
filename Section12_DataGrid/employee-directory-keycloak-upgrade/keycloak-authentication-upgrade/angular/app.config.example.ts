import {
  APP_INITIALIZER,
  ApplicationConfig
} from '@angular/core';

import {
  provideHttpClient,
  withInterceptors
} from '@angular/common/http';

import { KeycloakService } from './core/auth/keycloak.service';
import { authInterceptor } from './core/auth/auth.interceptor';

function initializeKeycloak(
  keycloak: KeycloakService
): () => Promise<boolean> {
  return () => keycloak.initialize();
}

export const appConfig: ApplicationConfig = {
  providers: [
    provideHttpClient(
      withInterceptors([authInterceptor])
    ),
    {
      provide: APP_INITIALIZER,
      useFactory: initializeKeycloak,
      deps: [KeycloakService],
      multi: true
    }
  ]
};
