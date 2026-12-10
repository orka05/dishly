/** An entry from an admin-managed list, such as a meal type or a measurement unit. */
export interface CatalogOption {
  code: string;
  name: string;
}

export interface IngredientOption {
  id: number;
  name: string;
  /** Branded ingredients are shown in a different color than generic ones. */
  brand: string | null;
  category: string;
  defaultUnitCode: string;
  allergens: string[];
}

/** Everything the recipe form needs to fill its selects and the ingredient picker. */
export interface RecipeFormOptions {
  mealTypes: CatalogOption[];
  dishTypes: CatalogOption[];
  dietTypes: CatalogOption[];
  preparationTypes: CatalogOption[];
  units: CatalogOption[];
  ingredients: IngredientOption[];
}

/** JSON part of the create request; photos and the video are sent as separate multipart parts. */
export interface CreateRecipeRequest {
  title: string;
  mealTypeCode: string;
  dishTypeCode: string;
  dietTypeCode: string;
  servings: number;
  totalMinutes: number;
  ingredients: {
    ingredientId: number;
    quantity: number | null;
    unitCode: string;
    notes: string;
  }[];
  steps: {
    title: string;
    instructions: string;
    preparationTypeCode: string;
    durationMinutes: number | null;
    /** How many of the uploaded step photos belong to this step, in order. */
    photoCount: number;
  }[];
  videoUrl: string | null;
  country: string;
  region: string;
  city: string;
  story: string;
}
