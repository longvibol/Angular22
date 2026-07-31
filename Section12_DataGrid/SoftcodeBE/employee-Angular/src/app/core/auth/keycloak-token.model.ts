export interface KeycloakTokenResponse {
  access_token: string;
  expires_in: number;
  refresh_expires_in: number;
  refresh_token?: string;
  token_type: string;
  id_token?: string;
  scope: string;
}

export interface JwtRoleContainer {
  roles?: string[];
}

export interface JwtPayload {
  exp?: number;
  preferred_username?: string;
  scope?: string;

  realm_access?: JwtRoleContainer;

  resource_access?: Record<string, JwtRoleContainer>;

  // These two claims support installations that use a custom protocol mapper.
  roles?: string[];
  authorities?: string[];
}
