import { HttpClient, HttpHeaders, HttpParams } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, map, Observable, tap, throwError } from 'rxjs';

import { environment } from '../../../environments/environment';
import { KeycloakTokenResponse } from './keycloak-token.model';
import { TokenStorageService } from './token-storage.service';

@Injectable({
  providedIn: 'root',
})
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly router = inject(Router);
  private readonly tokenStorage = inject(TokenStorageService);

  private readonly tokenUrl =
    `${environment.keycloak.url}` +
    `/realms/${environment.keycloak.realm}` +
    '/protocol/openid-connect/token';

  login(username: string, password: string): Observable<void> {
    const body = new HttpParams()
      .set('client_id', environment.keycloak.clientId)
      .set('grant_type', 'password')
      .set('username', username)
      .set('password', password)
      // Explicitly request the role and API audience scopes. Default scopes
      // are normally included by Keycloak, but this also works when they are
      // configured as optional client scopes.
      .set('scope', environment.keycloak.scopes.join(' '));

    return this.http
      .post<KeycloakTokenResponse>(this.tokenUrl, body.toString(), {
        headers: new HttpHeaders({
          'Content-Type': 'application/x-www-form-urlencoded',
        }),
      })
      .pipe(
        tap((response) => {
          this.tokenStorage.saveTokens(response);
        }),
        map(() => undefined),
        catchError((error: unknown) => {
          this.tokenStorage.clear();
          return throwError(() => error);
        }),
      );
  }

  refreshAccessToken(): Observable<string> {
    const refreshToken = this.tokenStorage.getRefreshToken();

    if (!refreshToken) {
      return throwError(() => new Error('No refresh token is available'));
    }

    const body = new HttpParams()
      .set('client_id', environment.keycloak.clientId)
      .set('grant_type', 'refresh_token')
      .set('refresh_token', refreshToken);

    return this.http
      .post<KeycloakTokenResponse>(this.tokenUrl, body.toString(), {
        headers: new HttpHeaders({
          'Content-Type': 'application/x-www-form-urlencoded',
        }),
      })
      .pipe(
        tap((response) => {
          this.tokenStorage.saveTokens(response);
        }),
        map((response) => response.access_token),
        catchError((error: unknown) => {
          this.tokenStorage.clear();
          return throwError(() => error);
        }),
      );
  }

  logout(): void {
    this.clearSession();
    void this.router.navigate(['/login']);
  }

  clearSession(): void {
    this.tokenStorage.clear();
  }

  isAuthenticated(): boolean {
    return this.tokenStorage.isAuthenticated();
  }

  getUsername(): string | null {
    return this.tokenStorage.getUsername();
  }

  hasEmployeeAdminRole(): boolean {
    return this.tokenStorage.hasRole(
      environment.keycloak.requiredAdminRole,
      environment.keycloak.apiClientId,
    );
  }

  getAdminRoleDiagnostic(): string {
    return this.tokenStorage.getRoleDiagnostic(environment.keycloak.apiClientId);
  }
}
