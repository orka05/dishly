export type Catalog =
  'meal-types' | 'dish-types' | 'diet-types' | 'ingredient-categories' | 'allergens';

export interface CatalogEntry {
  code: string;
  name: string;
}
export type SuggestionStatus = 'PENDING' | 'ACCEPTED' | 'REJECTED';

export interface CategorySuggestion {
  id: string;
  name: string;
  ingredient: string;
  author: string | null;
  explanation: string;
  status: SuggestionStatus;
  createdAt: string;
  approvedName: string | null;
}
