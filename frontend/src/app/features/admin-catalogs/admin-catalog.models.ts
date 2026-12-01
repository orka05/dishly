export type Catalog =
  'meal-types' | 'dish-types' | 'diet-types' | 'ingredient-categories' | 'allergens';

export interface CatalogEntry {
  code: string;
  name: string;
}
