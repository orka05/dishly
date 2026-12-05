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
