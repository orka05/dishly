import { HttpErrorResponse } from '@angular/common/http';
import { inject, NgModule } from '@angular/core';
import { ResolveFn, Router, RouterModule, Routes } from '@angular/router';
import { catchError, of } from 'rxjs';
import { userGuard } from './core/guards/auth-guard';
import { RecipeApi, RecipeDetails } from './core/recipe-api';
import { AuthSession } from './core/services/auth-session';

const resolveRecipe: ResolveFn<RecipeDetails | 'not-found' | 'error'> = (route) => {
  const id = route.paramMap.get('id');
  if (!id || !/^[1-9]\d*$/.test(id)) return 'not-found';

  return inject(RecipeApi)
    .getDetails(id)
    .pipe(
      catchError((error: HttpErrorResponse) =>
        of<'not-found' | 'error'>(error.status === 404 ? 'not-found' : 'error'),
      ),
    );
};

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
    loadChildren: () => import('./features/auth/auth-module').then((module) => module.AuthModule),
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
