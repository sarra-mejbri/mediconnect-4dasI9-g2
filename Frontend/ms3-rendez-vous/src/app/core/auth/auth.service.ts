import { Injectable, inject } from '@angular/core';
import { OAuthService } from 'angular-oauth2-oidc';

export type UserRole = 'PATIENT' | 'MEDECIN' | 'ADMIN' | 'COMPTE';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly oauth = inject(OAuthService);

  isAuthenticated(): boolean {
    return this.oauth.hasValidAccessToken();
  }

  currentRole(): UserRole {
    const claims = this.currentClaims();
    const realmAccess = claims['realm_access'] as { roles?: unknown } | undefined;
    const resources = claims['resource_access'] as Record<string, { roles?: unknown }> | undefined;
    const values = [
      realmAccess?.roles,
      ...Object.values(resources ?? {}).map((resource) => resource.roles),
    ];
    const roles = values
      .flatMap((value) => (Array.isArray(value) ? value : []))
      .filter((value): value is string => typeof value === 'string')
      .map((role) => role.toUpperCase().replace(/^ROLE_/, ''));
    return (
      (['ADMIN', 'MEDECIN', 'PATIENT'] as const).find((role) => roles.includes(role)) ?? 'COMPTE'
    );
  }

  private currentClaims(): Record<string, unknown> {
    const identity = this.oauth.getIdentityClaims() as Record<string, unknown> | null;
    try {
      const payload = this.oauth.getAccessToken().split('.')[1];
      if (!payload) return identity ?? {};
      const normalized = payload.replace(/-/g, '+').replace(/_/g, '/');
      const decoded = JSON.parse(
        atob(normalized.padEnd(Math.ceil(normalized.length / 4) * 4, '=')),
      ) as Record<string, unknown>;
      return { ...decoded, ...(identity ?? {}) };
    } catch {
      return identity ?? {};
    }
  }
}
