import { AuthSession } from '../../core/services/auth-session';
import { PhotoMenu } from '../reports/photo-menu';
import { Reports } from '../reports/reports';
import { rxResource } from '@angular/core/rxjs-interop';
import { DecimalPipe, Location } from '@angular/common';
import { Component, computed, inject, input, linkedSignal, signal } from '@angular/core';
import { ShoppingList } from '../../core/models/shopping-list.models';
import { RecipeShoppingDialog } from './recipe-shopping-dialog';
import { Router, RouterLink } from '@angular/router';
import { recipeNavigationState } from '../../core/recipe-navigation';
import { FavoriteButton } from '../../shared/components/favorite-button/favorite-button';
import { recipeImageUrl } from '../../shared/recipe-image-url';
import type { RecipePageData } from './recipe-resolver';
import { SiteNavigation } from '../../layout/site-navigation/site-navigation';

@Component({
  selector: 'app-recipe-page',
  imports: [
    SiteNavigation,
    DecimalPipe,
    FavoriteButton,
    RouterLink,
    PhotoMenu,
    RecipeShoppingDialog,
  ],
  templateUrl: './recipe-page.html',
  styleUrl: './recipe-page.css',
})
export class RecipePage {
  readonly recipe = input.required<RecipePageData>();
  protected readonly servings = linkedSignal(() => {
    const meal = this.recipe();
    return typeof meal === 'string' ? 1 : meal.servings;
  });
  protected readonly ingredients = computed(() => {
    const meal = this.recipe();
    if (typeof meal === 'string') return [];
    const servings = this.servings();
    return meal.ingredients.map((item) => ({
      ...item,
      // Round from the original amount in thousandths, matching the shopping list's precision.
      quantity:
        item.quantity === null
          ? null
          : Math.max(1, Math.round((Math.round(item.quantity * 1000) * servings) / meal.servings)) /
            1000,
    }));
  });
  protected readonly shoppingOpen = signal(false);
  protected readonly addedTo = linkedSignal<ShoppingList | null>(() => {
    this.recipe();
    return null;
  });
  protected readonly session = inject(AuthSession);
  protected readonly reports = inject(Reports);
  protected readonly image = recipeImageUrl;
  protected readonly photos = rxResource({
    params: () => {
      const meal = this.recipe();
      return typeof meal !== 'string' && this.session.user()?.role === 'USER' ? meal.id : undefined;
    },
    stream: ({ params }) => this.reports.targets(params),
  });
  private readonly location = inject(Location);
  private readonly router = inject(Router);
  protected readonly imageUrl = computed(() => {
    const recipe = this.recipe();
    return typeof recipe === 'string' ? '' : recipeImageUrl(recipe.coverImagePath);
  });

  protected goBack(): void {
    if (recipeNavigationState(this.location).openedFromRecipeCard) {
      this.location.back();
      return;
    }
    void this.router.navigateByUrl('/', { replaceUrl: true });
  }
}
