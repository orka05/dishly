import { Location } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, inject, input, linkedSignal, signal, viewChild } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { Router, RouterLink } from '@angular/router';
import { Observable, switchMap } from 'rxjs';

import { ProfileChanges, UserProfile } from '../../core/models/profile.models';
import { RecipeCard } from '../../core/models/recipe.models';
import { recipeNavigationState, rememberRecipeListTab } from '../../core/recipe-navigation';
import { AuthSession } from '../../core/services/auth-session';
import { FavoriteRecipes } from '../../core/services/favorite-recipes';
import { ProfileApi } from '../../core/services/profile-api';
import { SiteNavigation } from '../../layout/site-navigation/site-navigation';
import { ConfirmDialog } from '../../shared/components/confirm-dialog/confirm-dialog';
import { MealCard } from '../../shared/components/meal-card/meal-card';
import { CategorySuggestionForm } from '../category-suggestion-form/category-suggestion-form';
import { ProfileEditDialog } from './profile-edit-dialog/profile-edit-dialog';
import { ProfileHeader } from './profile-header/profile-header';

import { MyReports } from '../reports/my-reports';

type ProfileTab = 'recipes' | 'favorites' | 'reports';

/** `/profile` shows the logged-in user's own profile; `/profile/:username` shows anyone's profile. */
@Component({
  selector: 'app-profile-page',
  imports: [
    SiteNavigation,
    ProfileHeader,
    MyReports,
    MealCard,
    ProfileEditDialog,
    ConfirmDialog,
    RouterLink,
    CategorySuggestionForm,
  ],
  templateUrl: './profile-page.html',
  styleUrl: './profile-page.css',
})
export class ProfilePage {
  /** Route parameter; empty on `/profile`. */
  readonly username = input<string>();
  readonly tab = input<string>();

  private readonly session = inject(AuthSession);
  private readonly router = inject(Router);
  private readonly location = inject(Location);
  private readonly api = inject(ProfileApi);
  protected readonly favorites = inject(FavoriteRecipes);
  protected readonly isOwnUserProfile = computed(
    () => this.isOwnProfile() && this.session.user()?.role === 'USER',
  );

  protected readonly isOwnProfile = computed(() => {
    const current = this.session.user()?.username;
    const requested = this.username();
    return !requested || requested.toLowerCase() === current?.toLowerCase();
  });

  protected readonly profile = rxResource({
    params: () => this.username() ?? this.session.user()?.username,
    stream: ({ params: username }) => this.api.getProfile(username),
  });

  protected readonly activeTab = linkedSignal<ProfileTab>(() => {
    if (!this.isOwnProfile()) return 'recipes';
    const tab = this.tab() ?? recipeNavigationState(this.location).recipeListTab;
    if (tab === 'reports' && this.isOwnUserProfile()) return 'reports';
    return tab === 'favorites' ? 'favorites' : 'recipes';
  });

  protected readonly locations = rxResource({
    params: () => (this.isOwnProfile() ? true : undefined),
    stream: () => this.api.getLocations(),
  });

  protected readonly visibleRecipes = computed<RecipeCard[]>(() => {
    if (this.activeTab() === 'favorites') {
      return this.isOwnProfile() ? this.favorites.recipes() : [];
    }
    return this.profile.hasValue() ? this.profile.value().recipes : [];
  });

  protected readonly notFound = computed(
    () => (this.profile.error() as HttpErrorResponse | undefined)?.status === 404,
  );

  protected readonly actionError = signal<string | null>(null);
  protected readonly recipeToDelete = signal<RecipeCard | null>(null);
  private readonly deleteDialog = viewChild.required<ConfirmDialog>('deleteDialog');

  protected selectTab(tab: ProfileTab): void {
    this.activeTab.set(tab);
    rememberRecipeListTab(this.location, tab);
    if (this.tab() || tab === 'reports') {
      void this.router.navigate([], {
        queryParams: { tab: tab === 'recipes' ? null : tab, report: null },
        queryParamsHandling: 'merge',
        replaceUrl: true,
        state: { recipeListTab: tab },
      });
    }
  }

  protected saveProfile({ avatar, ...details }: ProfileChanges): void {
    let request: Observable<UserProfile> = this.api.updateProfile(details);
    if (avatar) {
      request = request.pipe(switchMap(() => this.api.uploadAvatar(avatar)));
    } else if (avatar === null) {
      request = request.pipe(switchMap(() => this.api.removeAvatar()));
    }
    this.run(request, (profile) => this.profile.set(profile), 'Your profile could not be saved.');
  }

  protected askToDelete(recipe: RecipeCard): void {
    this.recipeToDelete.set(recipe);
    this.deleteDialog().open();
  }

  protected deleteRecipe(): void {
    const recipe = this.recipeToDelete();
    if (!recipe) {
      return;
    }
    this.run(
      this.api.deleteRecipe(recipe.id),
      () => {
        this.favorites.forgetDeletedRecipe(recipe.id);
        this.profile.update((profile) =>
          profile
            ? {
                ...profile,
                recipeCount: profile.recipeCount - 1,
                recipes: profile.recipes.filter((item) => item.id !== recipe.id),
              }
            : profile,
        );
      },
      'The recipe could not be deleted.',
    );
    this.recipeToDelete.set(null);
  }

  protected logout(): void {
    this.session.end();
    this.router.navigate(['/']);
  }

  private run<T>(request: Observable<T>, onSuccess: (value: T) => void, failure: string): void {
    this.actionError.set(null);
    request.subscribe({
      next: onSuccess,
      error: (error: HttpErrorResponse) => this.actionError.set(error.error?.detail ?? failure),
    });
  }
}
