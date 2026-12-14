import { Location } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { toObservable, toSignal } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { catchError, map, of, startWith, switchMap } from 'rxjs';
import { PantryRecipes, RecipeCard } from '../../core/models/recipe.models';
import { RecipeApi } from '../../core/recipe-api';
import { recipeNavigationState, rememberRecipeListTab } from '../../core/recipe-navigation';
import { AuthSession } from '../../core/services/auth-session';
import { SiteNavigation } from '../../layout/site-navigation/site-navigation';
import { MealCard } from '../../shared/components/meal-card/meal-card';

type RecipeListState =
  | { readonly status: 'loading' | 'error' | 'signed-out' }
  | {
      readonly status: 'ready';
      readonly cards: readonly RecipeCard[];
      readonly ingredients?: PantryRecipes['ingredients'];
    };

@Component({
  selector: 'app-home-page',
  imports: [SiteNavigation, MealCard, RouterLink],
  templateUrl: './home-page.html',
  styleUrl: './home-page.css',
})
export class HomePage {
  private readonly recipes = inject(RecipeApi);
  private readonly session = inject(AuthSession);
  private readonly location = inject(Location);
  protected readonly sections = [
    { id: 'popular', title: 'Popular', description: 'Highest-rated recipes', sort: 'rating' },
    { id: 'recent', title: 'Newest', description: 'Recently added recipes', sort: 'newest' },
    { id: 'ingredients', title: 'From my ingredients', description: 'Recipes you can make with your ingredients', sort: null },
  ] as const;
  protected readonly activeTab = signal(
    Math.max(0, this.sections.findIndex(({ id }) => id === recipeNavigationState(this.location).recipeListTab)),
  );
  private readonly request = computed(() => ({
    sort: this.sections[this.activeTab()].sort,
    userId: this.session.user()?.id,
  }));
  protected readonly filtersOpen = signal(false);
  protected readonly recipeName = signal('');
  protected readonly query = computed(() => this.recipeName().trim().toLowerCase());
  private readonly results = toSignal(
    toObservable(this.request).pipe(
      switchMap(({ sort, userId }) => {
        if (!sort && userId === undefined) return of<RecipeListState>({ status: 'signed-out' });

        const recipes = sort
          ? this.recipes.getCards(sort).pipe(
              map((cards): RecipeListState => ({ status: 'ready', cards })),
            )
          : this.recipes.getPantryRecipes().pipe(
              map(({ ingredients, recipes }): RecipeListState => ({
                status: 'ready', cards: recipes, ingredients,
              })),
            );
        return recipes.pipe(
          catchError(() => of<RecipeListState>({ status: 'error' })),
          startWith<RecipeListState>({ status: 'loading' }),
        );
      }),
    ),
    { initialValue: { status: 'loading' } as RecipeListState },
  );

  protected readonly filteredResults = computed(() => {
    const result = this.results();
    const query = this.query();
    if (result.status !== 'ready') return result;

    return {
      ...result,
      hasRecipes: result.cards.length > 0,
      cards: query ? result.cards.filter(card => card.title.toLowerCase().includes(query)) : result.cards,
    };
  });

  protected selectTab(index: number): void {
    this.activeTab.set(index);
    rememberRecipeListTab(this.location, this.sections[index].id);
  }

  protected moveTabFocus(event: KeyboardEvent): void {
    const tab = event.target;
    if (!(tab instanceof HTMLButtonElement) || tab.getAttribute('role') !== 'tab') {
      return;
    }

    const last = this.sections.length - 1;
    const current = this.activeTab();
    let next: number;
    switch (event.key) {
      case 'ArrowRight':
        next = current === last ? 0 : current + 1;
        break;
      case 'ArrowLeft':
        next = current === 0 ? last : current - 1;
        break;
      case 'Home':
        next = 0;
        break;
      case 'End':
        next = last;
        break;
      default:
        return;
    }

    event.preventDefault();
    this.selectTab(next);
    tab.parentElement?.querySelectorAll('button')[next]?.focus();
  }
}
