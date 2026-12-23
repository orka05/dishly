import { AuthSession } from '../../core/services/auth-session';
import { PhotoMenu } from '../reports/photo-menu';
import { Reports } from '../reports/reports';
import { rxResource } from '@angular/core/rxjs-interop';
import { DecimalPipe, Location } from '@angular/common';
import { Component, computed, inject, input } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { recipeNavigationState } from '../../core/recipe-navigation';
import { FavoriteButton } from '../../shared/components/favorite-button/favorite-button';
import { recipeImageUrl } from '../../shared/recipe-image-url';
import type { RecipePageData } from './recipe-resolver';
import { SiteNavigation } from '../../layout/site-navigation/site-navigation';

@Component({
  selector: 'app-recipe-page',
  imports: [SiteNavigation, DecimalPipe, FavoriteButton, RouterLink, PhotoMenu],
  templateUrl: './recipe-page.html',
  styleUrl: './recipe-page.css',
})
export class RecipePage {
  readonly recipe = input.required<RecipePageData>();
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
