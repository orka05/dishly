export type MapSource = 'AUTHOR' | 'ORIGIN';

export interface RecipeMarker {
  readonly id: number;
  readonly title: string;
  readonly location: string;
  readonly latitude: number;
  readonly longitude: number;
}

export interface RecipeCard {
  readonly id: number;
  readonly authorId: number;
  readonly title: string;
  readonly coverImagePath: string;
  readonly totalMinutes: number;
  readonly servings: number;
  readonly averageRating: number | null;
  readonly ratingCount: number;
  readonly createdAt: string;
}

export interface RecipeDetails extends RecipeCard {
  readonly authorUsername: string;
  readonly authorProfileAvailable: boolean;
  readonly description: string | null;
  readonly ingredients: readonly {
    readonly id: number;
    readonly position: number;
    readonly name: string;
    readonly defaultUnitCode: string;
    readonly quantity: number | null;
    readonly unitCode: string | null;
    readonly unit: string | null;
    readonly notes: string | null;
  }[];
  readonly steps: readonly {
    readonly position: number;
    readonly title: string | null;
    readonly instructions: string;
  }[];
}

export interface PantryRecipes {
  readonly ingredients: readonly { readonly id: number; readonly name: string }[];
  readonly recipes: readonly RecipeCard[];
}
