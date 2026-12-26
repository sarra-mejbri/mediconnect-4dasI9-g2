import { inject } from '@angular/core';
import { CanActivateChildFn, CanActivateFn, Router } from '@angular/router';
import { AuthService } from '../services/auth-service';

// Bloque les pages si l'utilisateur n'est pas connecte (-> page Keycloak) ou n'a pas le role demande
export const authGuard: CanActivateFn & CanActivateChildFn = (route) => {
  const auth = inject(AuthService);
  const router = inject(Router);

  if (!auth.isLoggedIn()) {
    auth.login();
    return false;
  }
  const roles = route.data['roles'] as string[] | undefined;
  if (roles && !auth.hasRole(...roles)) {
    return router.createUrlTree(['/home']);
  }
  return true;
};
