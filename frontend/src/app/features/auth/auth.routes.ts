import { Routes } from '@angular/router';

import { guestGuard } from '../../core/guards/guest-guard';

export const authRoutes: Routes = [
  {
    path: 'login',
    loadComponent: () => import('./pages/login/login').then(({ Login }) => Login),
    title: 'Login | Dishly',
    canActivate: [guestGuard],
  },
  {
    path: 'sign-up',
    loadComponent: () => import('./pages/sign-up/sign-up').then(({ SignUp }) => SignUp),
    title: 'Sign up | Dishly',
    canActivate: [guestGuard],
  },
  {
    path: 'activate',
    loadComponent: () =>
      import('./pages/activate-account/activate-account').then(({ ActivateAccount }) => ActivateAccount),
    title: 'Account activation | Dishly',
  },
  {
    path: 'forgot-password',
    loadComponent: () =>
      import('./pages/forgot-password/forgot-password').then(({ ForgotPassword }) => ForgotPassword),
    title: 'Forgot password | Dishly',
    canActivate: [guestGuard],
  },
  {
    // Opened from the reset email, so it works even if the user is still logged in somewhere.
    path: 'reset-password',
    loadComponent: () =>
      import('./pages/reset-password/reset-password').then(({ ResetPassword }) => ResetPassword),
    title: 'Reset password | Dishly',
  },
];
