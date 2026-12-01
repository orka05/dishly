import { computed, inject, Injectable, linkedSignal } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { firstValueFrom, map } from 'rxjs';

import { RecipeCard } from '../models/recipe.models';
import { AuthSession } from './auth-session';
import { ProfileApi } from './profile-api';

type SaveStatus = 'pending' | 'error';

@Injectable({ providedIn: 'root' })
export class FavoriteRecipes {
  private readonly api = inject(ProfileApi);
  private readonly session = inject(AuthSession);
  private readonly token = computed(() =>
    this.session.user()?.role === 'USER' ? this.session.accessToken() ?? undefined : undefined,
  );
  private readonly resource = rxResource({
    params: () => this.token(),
    stream: ({ params: token }) => this.api.getFavorites().pipe(map((recipes) => ({ token, recipes }))),
  });
  private readonly saves = linkedSignal({
    source: this.token,
    computation: () => new Map<number, SaveStatus>(),
  });

  readonly canSave = computed(() => this.token() !== undefined);
  readonly loading = this.resource.isLoading;
  readonly loadError = this.resource.error;
  private readonly current = computed(() => {
    if (!this.resource.hasValue()) return undefined;
    const result = this.resource.value();
    return result.token === this.token() ? result : undefined;
  });
  readonly ready = computed(() => this.current() !== undefined);
  readonly recipes = computed(() => this.current()?.recipes ?? []);
  readonly ids = computed(() => new Set(this.recipes().map(({ id }) => id)));
  readonly saveStatus = this.saves.asReadonly();

  retry(): void {
    this.resource.reload();
  }

  async toggle(recipe: RecipeCard): Promise<void> {
    const current = this.current();
    if (!current || this.saves().get(recipe.id) === 'pending') return;

    const saved = this.ids().has(recipe.id);
    this.setStatus(recipe.id, 'pending');
    try {
      await firstValueFrom(saved ? this.api.removeFavorite(recipe.id) : this.api.addFavorite(recipe.id));
      if (current.token !== this.token()) return;
      const latest = this.current();
      if (latest) {
        const recipes = saved
          ? latest.recipes.filter(({ id }) => id !== recipe.id)
          : [recipe, ...latest.recipes];
        this.resource.set({ ...latest, recipes });
      }
      this.setStatus(recipe.id);
    } catch {
      if (current.token === this.token()) this.setStatus(recipe.id, 'error');
    }
  }

  forgetDeletedRecipe(recipeId: number): void {
    const current = this.current();
    if (current) {
      this.resource.set({ ...current, recipes: current.recipes.filter(({ id }) => id !== recipeId) });
    }
  }

  private setStatus(recipeId: number, status?: SaveStatus): void {
    this.saves.update((previous) => {
      const next = new Map(previous);
      if (status) next.set(recipeId, status);
      else next.delete(recipeId);
      return next;
    });
  }
}
