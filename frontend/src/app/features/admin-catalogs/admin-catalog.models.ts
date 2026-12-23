export type Catalog = RecipeType | 'ingredient-categories' | 'allergens';

export type RecipeType = 'meal-types' | 'dish-types' | 'diet-types' | 'preparation-types';

export interface CatalogEntry {
  code: string;
  name: string;
}

export interface CatalogItem extends CatalogEntry {
  usageCount: number;
  examples: string | null;
  updatedAt: string | null;
}

export interface CatalogIngredient {
  id: number;
  name: string;
  linked: boolean;
}
export type SuggestionStatus = 'PENDING' | 'ACCEPTED' | 'REJECTED';

export interface CategorySuggestion {
  id: string;
  name: string;
  ingredient: string;
  author: string | null;
  explanation: string | null;
  status: SuggestionStatus;
  createdAt: string;
  approvedName: string | null;
}
