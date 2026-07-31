import { Injectable } from '@angular/core';

import { JwtPayload, KeycloakTokenResponse } from './keycloak-token.model';

@Injectable({
  providedIn: 'root',
})
export class TokenStorageService {
  private readonly accessTokenKey = 'employee-directory.access-token';

  private readonly refreshTokenKey = 'employee-directory.refresh-token';

  saveTokens(response: KeycloakTokenResponse): void {
    sessionStorage.setItem(this.accessTokenKey, response.access_token);

    if (response.refresh_token) {
      sessionStorage.setItem(this.refreshTokenKey, response.refresh_token);
    }
  }

  getAccessToken(): string | null {
    return sessionStorage.getItem(this.accessTokenKey);
  }

  getRefreshToken(): string | null {
    return sessionStorage.getItem(this.refreshTokenKey);
  }

  clear(): void {
    sessionStorage.removeItem(this.accessTokenKey);
    sessionStorage.removeItem(this.refreshTokenKey);
  }

  isAuthenticated(): boolean {
    const payload = this.getAccessTokenPayload();

    if (!payload?.exp) {
      return false;
    }

    // Consider the token expired 30 seconds early.
    return payload.exp * 1000 > Date.now() + 30_000;
  }

  getUsername(): string | null {
    return this.getAccessTokenPayload()?.preferred_username ?? null;
  }

  getResourceRoles(clientId: string): string[] {
    const payload = this.getAccessTokenPayload();

    return this.normalizeRoles(payload?.resource_access?.[clientId]?.roles);
  }

  getRealmRoles(): string[] {
    return this.normalizeRoles(this.getAccessTokenPayload()?.realm_access?.roles);
  }

  getCustomMappedRoles(): string[] {
    const payload = this.getAccessTokenPayload();

    return this.normalizeRoles([...(payload?.roles ?? []), ...(payload?.authorities ?? [])]);
  }

  hasResourceRole(role: string, clientId: string): boolean {
    return this.includesRole(this.getResourceRoles(clientId), role);
  }

  /**
   * Checks the normal Keycloak client-role claim first. Realm and top-level
   * claims are accepted as fallbacks for realms that use custom mappers.
   */
  hasRole(role: string, clientId: string): boolean {
    return (
      this.hasResourceRole(role, clientId) ||
      this.includesRole(this.getRealmRoles(), role) ||
      this.includesRole(this.getCustomMappedRoles(), role)
    );
  }

  getAccessTokenPayload(): JwtPayload | null {
    const token = this.getAccessToken();

    return token ? this.decodeToken(token) : null;
  }

  getRoleDiagnostic(clientId: string): string {
    const resourceRoles = this.getResourceRoles(clientId);
    const realmRoles = this.getRealmRoles();
    const customRoles = this.getCustomMappedRoles();

    return [
      `${clientId}: [${resourceRoles.join(', ')}]`,
      `realm: [${realmRoles.join(', ')}]`,
      `custom: [${customRoles.join(', ')}]`,
    ].join('; ');
  }

  private includesRole(roles: string[], expectedRole: string): boolean {
    const normalizedExpectedRole = expectedRole.trim().toUpperCase();

    return roles.some((role) => role.toUpperCase() === normalizedExpectedRole);
  }

  private normalizeRoles(roles: string[] | undefined): string[] {
    if (!roles) {
      return [];
    }

    return roles.map((role) => role.trim()).filter((role) => role.length > 0);
  }

  private decodeToken(token: string): JwtPayload | null {
    try {
      const parts = token.split('.');

      if (parts.length !== 3) {
        return null;
      }

      let base64 = parts[1].replace(/-/g, '+').replace(/_/g, '/');

      while (base64.length % 4 !== 0) {
        base64 += '=';
      }

      const binary = atob(base64);
      const bytes = Uint8Array.from(binary, (character) => character.charCodeAt(0));
      const decoded = new TextDecoder().decode(bytes);

      return JSON.parse(decoded) as JwtPayload;
    } catch {
      return null;
    }
  }
}
