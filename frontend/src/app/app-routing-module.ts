import { inject, NgModule } from '@angular/core';
import { Router, RouterModule, Routes } from '@angular/router';
import { userGuard } from './core/guards/auth-guard';
import { AuthSession } from './core/services/auth-session';
import { resolveRecipe } from './features/recipe-page/recipe-resolver';

const routes: Routes = [
  {
    path: 'admin',
    loadComponent: () =>
      import('./features/admin-catalogs/admin-catalogs').then((m) => m.AdminCatalogs),
    title: 'Administration | Dishly',
  },
  {
    path: '',
    pathMatch: 'full',
    canActivate: [
      (route) =>
        inject(AuthSession).user()?.role === 'ADMIN' && route.queryParamMap.get('view') !== 'app'
          ? inject(Router).createUrlTree(['/admin'])
          : true,
    ],
    loadComponent: () => import('./features/home-page/home-page').then((module) => module.HomePage),
  },
  {
    path: 'recipes/:id',
    loadComponent: () =>
      import('./features/recipe-page/recipe-page').then((module) => module.RecipePage),
    resolve: { recipe: resolveRecipe },
  },
  {
    path: 'profile',
    loadComponent: () =>
      import('./features/profile-page/profile-page').then((module) => module.ProfilePage),
    canActivate: [userGuard],
    title: 'Profile | Dishly',
  },
  {
    path: 'profile/:username',
    loadComponent: () =>
      import('./features/profile-page/profile-page').then((module) => module.ProfilePage),
    title: 'Profile | Dishly',
  },
  { path: 'account', redirectTo: 'profile' },
  {
    path: '',
    loadChildren: () => import('./features/auth/auth.routes').then(({ authRoutes }) => authRoutes),
  },
  { path: '**', redirectTo: '' },
];

@NgModule({
  imports: [
    RouterModule.forRoot(routes, {
      bindToComponentInputs: true,
      scrollPositionRestoration: 'enabled',
    }),
  ],
  exports: [RouterModule],
})
export class AppRoutingModule {}
