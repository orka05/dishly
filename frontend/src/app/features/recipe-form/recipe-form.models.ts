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

/**
 * Recipe data of the recipe form, the same shape as the backend's RecipeRequest. It is the JSON part of the create and
 * update requests, whose new files are separate multipart parts, and the response that fills the form for editing.
 * The `existing...` fields are paths of media the recipe already has; media that are not listed are removed.
 */
export interface RecipeRequest {
  title: string;
  mealTypeCode: string;
  dishTypeCode: string;
  dietTypeCode: string;
  servings: number;
  totalMinutes: number;
  ingredients: {
    ingredientId: number;
    quantity: number | null;
    unitCode: string | null;
    notes: string | null;
  }[];
  steps: {
    title: string | null;
    instructions: string;
    preparationTypeCode: string;
    durationMinutes: number | null;
    /** How many of the uploaded step photos belong to this step, in order, after its existing photos. */
    photoCount: number;
    existingPhotos: string[];
  }[];
  videoUrl: string | null;
  country: string | null;
  region: string | null;
  city: string | null;
  story: string | null;
  existingCover: string | null;
  existingGallery: string[];
  existingVideo: string | null;
}
