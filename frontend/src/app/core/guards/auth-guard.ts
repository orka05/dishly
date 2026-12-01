import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';

import { AuthSession } from '../services/auth-session';

/** Pages for regular users only; administrators are sent to their own area. */
export const userGuard: CanActivateFn = () => {
  const role = inject(AuthSession).user()?.role;
  if (role === 'USER') {
    return true;
  }
  return inject(Router).createUrlTree([role === 'ADMIN' ? '/admin' : '/login']);
};
