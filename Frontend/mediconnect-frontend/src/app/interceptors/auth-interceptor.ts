import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { catchError, throwError } from 'rxjs';
import { AuthService } from '../services/auth-service';

// Ajoute "Authorization: Bearer <token>" a chaque appel vers la Gateway (/api/...)
export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const auth = inject(AuthService);
  const token = auth.getToken();
  const versApi = req.url.startsWith('/api');

  if (token && versApi) {
    req = req.clone({ setHeaders: { Authorization: `Bearer ${token}` } });
  }

  return next(req).pipe(
    catchError((err: HttpErrorResponse) => {
      if (err.status === 401 && versApi) {
        auth.logout(true); // token expire ou invalide -> retour a la connexion
      }
      return throwError(() => err);
    }),
  );
};
