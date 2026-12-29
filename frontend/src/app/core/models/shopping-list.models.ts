export interface ShoppingListInput {
  name: string;
  plannedDate: string | null;
  reminderAt: string | null;
  permanent: boolean;
}

export interface ShoppingItemInput {
  ingredientId: number;
  quantity: number;
  unitCode: string;
}

export interface ShoppingItem extends ShoppingItemInput {
  id: number;
  name: string;
  brand: string | null;
  purchased: boolean;
}

export interface ShoppingList extends ShoppingListInput {
  id: number;
  createdAt: string;
  archivedAt: string | null;
  items: ShoppingItem[];
}

export interface ShoppingOptions {
  ingredients: { id: number; name: string; brand: string | null; category: string }[];
  units: { code: string; name: string }[];
}
