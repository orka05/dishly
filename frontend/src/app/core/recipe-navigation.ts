import { Location } from '@angular/common';

interface RecipeNavigationState {
  readonly openedFromRecipeCard?: boolean;
  readonly recipeListTab?: string;
}

export const recipeCardNavigation: RecipeNavigationState = { openedFromRecipeCard: true };

export function recipeNavigationState(location: Location): RecipeNavigationState {
  return (location.getState() as RecipeNavigationState | null) ?? {};
}

export function rememberRecipeListTab(location: Location, tab: string): void {
  location.replaceState(location.path(true), '', {
    ...recipeNavigationState(location),
    recipeListTab: tab,
  });
}
