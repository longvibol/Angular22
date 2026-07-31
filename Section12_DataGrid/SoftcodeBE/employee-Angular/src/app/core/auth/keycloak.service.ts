import { Injectable } from '@angular/core';
import Keycloak, { KeycloakInitOptions, KeycloakTokenParsed } from 'keycloak-js';

import { environment } from '../../../environments/environment';

@Injectable({
  providedIn: 'root',
})
export class KeycloakService {
  private readonly resourceClientId = 'employee-api';

  private readonly keycloak = new Keycloak({
    url: environment.keycloak.url,
    realm: environment.keycloak.realm,
    clientId: environment.keycloak.clientId,
  });

  async initialize(): Promise<boolean> {
    const options: KeycloakInitOptions = {
      onLoad: 'check-sso',
      pkceMethod: 'S256',
      checkLoginIframe: false,

      // This must be listed in Keycloak's Valid redirect URIs.
      redirectUri: `${window.location.origin}/`,
    };

    return this.keycloak.init(options);
  }

  login(): Promise<void> {
    return this.keycloak.login({
      // This must also be listed in Valid redirect URIs.
      redirectUri: `${window.location.origin}/employees`,
    });
  }

  logout(): Promise<void> {
    return this.keycloak.logout({
      redirectUri: `${window.location.origin}/`,
    });
  }

  isAuthenticated(): boolean {
    return this.keycloak.authenticated === true;
  }

  async getAccessToken(): Promise<string | null> {
    if (!this.keycloak.authenticated) {
      return null;
    }

    await this.keycloak.updateToken(30);

    return this.keycloak.token ?? null;
  }

  getUsername(): string | null {
    const token = this.keycloak.tokenParsed as KeycloakTokenParsed | undefined;

    return token?.['preferred_username'] ?? null;
  }

  hasRealmRole(role: string): boolean {
    return this.keycloak.hasRealmRole(role);
  }

  hasResourceRole(role: string, clientId: string = this.resourceClientId): boolean {
    return this.keycloak.hasResourceRole(role, clientId);
  }
}
