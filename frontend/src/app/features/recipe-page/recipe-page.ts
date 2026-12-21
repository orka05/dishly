import { AuthSession } from '../../core/services/auth-session';
import { ReportContent } from '../reports/report-content';
import { DecimalPipe, Location } from '@angular/common';
import { Component, computed, inject, input, viewChild } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { recipeNavigationState } from '../../core/recipe-navigation';
import { FavoriteButton } from '../../shared/components/favorite-button/favorite-button';
import { recipeImageUrl } from '../../shared/recipe-image-url';
import type { RecipePageData } from './recipe-resolver';
import { SiteNavigation } from '../../layout/site-navigation/site-navigation';

@Component({
  selector: 'app-recipe-page',
  imports: [SiteNavigation, DecimalPipe, FavoriteButton, RouterLink, ReportContent],
  templateUrl: './recipe-page.html',
  styleUrl: './recipe-page.css',
})
export class RecipePage {
  protected readonly reportContent = viewChild(ReportContent);
  protected readonly session = inject(AuthSession);
  readonly recipe = input.required<RecipePageData>();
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
