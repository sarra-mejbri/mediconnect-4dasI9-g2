import { isDevMode, inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService, UserRole } from '../auth/auth.service';

export const roleGuard: CanActivateFn = (route) => {
  if (isDevMode()) return true;
  const auth = inject(AuthService);
  if (!auth.isAuthenticated()) return inject(Router).createUrlTree(['/']);
  const requiredRole = route.data['role'] as UserRole | undefined;
  return requiredRole && auth.currentRole() === requiredRole
    ? true
    : inject(Router).createUrlTree(['/unauthorized']);
};
