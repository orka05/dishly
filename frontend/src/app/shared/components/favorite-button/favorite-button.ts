import { ChangeDetectionStrategy, Component, computed, inject, input } from '@angular/core';

import { RecipeCard } from '../../../core/models/recipe.models';
import { FavoriteRecipes } from '../../../core/services/favorite-recipes';

@Component({
  selector: 'app-favorite-button',
  templateUrl: './favorite-button.html',
  styleUrl: './favorite-button.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class FavoriteButton {
  readonly recipe = input.required<RecipeCard>();
  readonly variant = input<'card' | 'details'>('card');

  protected readonly favorites = inject(FavoriteRecipes);
  protected readonly saved = computed(() => this.favorites.ids().has(this.recipe().id));
  protected readonly status = computed(() => this.favorites.saveStatus().get(this.recipe().id));
  protected readonly label = computed(() => {
    if (!this.favorites.canSave()) return 'Sign in as a user to save favorites';
    if (this.favorites.loadError()) return 'Retry loading favorites';
    if (!this.favorites.ready()) return 'Loading favorites';
    return this.saved() ? 'Remove from favorites' : 'Add to favorites';
  });

  protected toggle(): void {
    if (this.favorites.loadError()) {
      this.favorites.retry();
      return;
    }
    void this.favorites.toggle(this.recipe());
  }
}
