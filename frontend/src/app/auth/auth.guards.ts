import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from './auth.service';

/** Solo con la sesion iniciada; si no, al login (y despues, de vuelta a donde iba). */
export const authGuard: CanActivateFn = async (_route, state) => {
  const auth = inject(AuthService);
  const router = inject(Router);
  await auth.whenReady();
  if (auth.user()) return true;
  return router.createUrlTree(['/login'], { queryParams: state.url !== '/' ? { volver: state.url } : {} });
};

/** El login solo tiene sentido sin sesion. */
export const guestGuard: CanActivateFn = async () => {
  const auth = inject(AuthService);
  const router = inject(Router);
  await auth.whenReady();
  return auth.user() ? router.createUrlTree(['/']) : true;
};
