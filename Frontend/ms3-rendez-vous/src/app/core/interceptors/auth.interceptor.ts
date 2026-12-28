import { HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { OAuthService } from 'angular-oauth2-oidc';

export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const oauthService = inject(OAuthService);
  const path = req.url.split('?')[0];
  const isMs3Api = /^\/api(?:\/|$)/.test(path) || /^https?:\/\/[^/]+\/api(?:\/|$)/.test(path);
  const localDevelopment = typeof location !== 'undefined'
    && (location.hostname === 'localhost' || location.hostname === '127.0.0.1');

  // Le profil MS3 local fournit une identité de développement sans jeton.
  // Un jeton Keycloak expiré ou émis pour un autre environnement provoquerait
  // un 401 avant que cette identité locale puisse être utilisée.
  if (isMs3Api && localDevelopment) {
    return next(req.clone({ headers: req.headers.delete('Authorization') }));
  }

  const token = oauthService.getAccessToken();

  if (token && isMs3Api) {
    const authReq = req.clone({
      setHeaders: {
        Authorization: `Bearer ${token}`,
      },
    });
    return next(authReq);
  }

  return next(req);
};
