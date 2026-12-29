import { inject } from '@angular/core';
import { Router, Routes } from '@angular/router';
import { userGuard } from './core/guards/auth-guard';
import { AuthSession } from './core/services/auth-session';
import { resolveRecipe } from './features/recipe-page/recipe-resolver';

export const routes: Routes = [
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
    path: 'map',
    loadComponent: () => import('./features/recipe-map/recipe-map').then((m) => m.RecipeMap),
    title: 'Recipe map | Dishly',
  },
  {
    path: 'recipes/new',
    loadComponent: () =>
      import('./features/recipe-form/recipe-form-page').then((module) => module.RecipeFormPage),
    canActivate: [userGuard],
    title: 'New recipe | Dishly',
  },
  {
    path: 'recipes/:id/edit',
    loadComponent: () =>
      import('./features/recipe-form/recipe-form-page').then((module) => module.RecipeFormPage),
    canActivate: [userGuard],
    title: 'Edit recipe | Dishly',
  },
  {
    path: 'recipes/:id',
    loadComponent: () =>
      import('./features/recipe-page/recipe-page').then((module) => module.RecipePage),
    resolve: { recipe: resolveRecipe },
  },
  {
    path: 'my-reports',
    redirectTo: '/profile?tab=reports',
    pathMatch: 'full',
  },
  {
    path: 'groceries',
    loadComponent: () =>
      import('./features/shopping-lists/shopping-lists').then((m) => m.ShoppingLists),
    canActivate: [userGuard],
    title: 'Groceries | Dishly',
  },
  {
    path: 'my-ingredients',
    loadComponent: () =>
      import('./features/user-ingredients/user-ingredients').then(
        (module) => module.UserIngredients,
      ),
    canActivate: [
      () =>
        inject(AuthSession).user()?.role === 'ADMIN'
          ? inject(Router).createUrlTree(['/admin'])
          : true,
    ],
    title: 'My Ingredients | Dishly',
  },
  {
    path: 'category-suggestions/new',
    redirectTo: 'profile',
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
