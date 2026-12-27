import { ApplicationConfig, LOCALE_ID, provideBrowserGlobalErrorListeners } from '@angular/core';
import { provideRouter } from '@angular/router';
import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { registerLocaleData } from '@angular/common';
import localeFr from '@angular/common/locales/fr';
import {
  AutoRefreshTokenService,
  INCLUDE_BEARER_TOKEN_INTERCEPTOR_CONFIG,
  IncludeBearerTokenCondition,
  UserActivityService,
  createInterceptorCondition,
  includeBearerTokenInterceptor,
  provideKeycloak,
  withAutoRefreshToken,
} from 'keycloak-angular';

import { routes } from './app.routes';

registerLocaleData(localeFr);

// Le token Keycloak est ajoute automatiquement a chaque appel vers la Gateway (/api/...)
const appelsGateway = createInterceptorCondition<IncludeBearerTokenCondition>({
  urlPattern: /^\/api\//i,
  bearerPrefix: 'Bearer',
});

export const appConfig: ApplicationConfig = {
  providers: [
    provideBrowserGlobalErrorListeners(),
    // Connexion par la page de Keycloak (Authorization Code + PKCE) avant d'afficher l'application
    provideKeycloak({
      config: {
        url: 'http://localhost:8180',
        realm: 'mediconnect',
        clientId: 'mediconnect-frontend',
      },
      initOptions: {
        onLoad: 'login-required',
        pkceMethod: 'S256',
        checkLoginIframe: false,
      },
      // Renouvelle le token tant que l'utilisateur est actif ; deconnexion apres 30 min d'inactivite
      features: [withAutoRefreshToken({ onInactivityTimeout: 'logout', sessionTimeout: 30 * 60 * 1000 })],
      providers: [AutoRefreshTokenService, UserActivityService],
    }),
    { provide: INCLUDE_BEARER_TOKEN_INTERCEPTOR_CONFIG, useValue: [appelsGateway] },
    provideHttpClient(withInterceptors([includeBearerTokenInterceptor])),
    provideRouter(routes),
    { provide: LOCALE_ID, useValue: 'fr-FR' },
  ],
};
