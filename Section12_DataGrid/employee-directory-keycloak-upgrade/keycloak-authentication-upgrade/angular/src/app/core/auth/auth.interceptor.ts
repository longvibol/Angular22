import { inject } from '@angular/core';
import { HttpInterceptorFn } from '@angular/common/http';
import { from, switchMap } from 'rxjs';

import { environment } from '../../../../environments/environment';
import { KeycloakService } from './keycloak.service';

export const authInterceptor: HttpInterceptorFn = (request, next) => {
  const keycloak = inject(KeycloakService);

  if (!request.url.startsWith(environment.apiUrl)) {
    return next(request);
  }

  return from(keycloak.getAccessToken()).pipe(
    switchMap(token => {
      if (!token) {
        return next(request);
      }

      return next(
        request.clone({
          setHeaders: {
            Authorization: `Bearer ${token}`
          }
        })
      );
    })
  );
};
