import { HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { AuthService } from './auth.service';

/**
 * Hängt an JEDEN Request den Authorization-Header. So muss kein Service selbst daran denken.
 * X-Requested-With sagt Spring Security: Das ist die App, kein Browser-Login-Fenster bei 401.
 */
export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const token = inject(AuthService).basicToken();
  const headers: Record<string, string> = { 'X-Requested-With': 'XMLHttpRequest' };
  if (token) {
    headers['Authorization'] = token;
  }
  return next(req.clone({ setHeaders: headers }));
};
