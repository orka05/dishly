import { Injectable } from '@angular/core';
import { Observable, of } from 'rxjs';

import { RecipeFormOptions } from './recipe-form.models';

// TODO: Load the options from the backend once the recipe endpoints exist.
// The values mirror backend/database/seed.sql so the form can be reviewed without a server.
const PREVIEW_OPTIONS: RecipeFormOptions = {
  mealTypes: [
    { code: 'BREAKFAST', name: 'Breakfast' },
    { code: 'LUNCH', name: 'Lunch' },
    { code: 'DINNER', name: 'Dinner' },
    { code: 'MAIN', name: 'Main course' },
    { code: 'APPETIZER', name: 'Appetizer' },
    { code: 'SALAD', name: 'Salad' },
    { code: 'DESSERT', name: 'Dessert' },
    { code: 'DRINK', name: 'Drink' },
  ],
  dishTypes: [
    { code: 'SOUP', name: 'Soup' },
    { code: 'STEW', name: 'Stew' },
    { code: 'PASTA', name: 'Pasta' },
    { code: 'PIZZA', name: 'Pizza' },
    { code: 'SANDWICH', name: 'Sandwich' },
    { code: 'BURGER', name: 'Burger' },
    { code: 'RISOTTO', name: 'Risotto' },
    { code: 'MEAT', name: 'Meat dish' },
    { code: 'FISH', name: 'Fish dish' },
    { code: 'VEGETABLE', name: 'Vegetable dish' },
    { code: 'BAKERY', name: 'Bakery' },
    { code: 'CAKE', name: 'Cake' },
    { code: 'LAYER_CAKE', name: 'Layer cake' },
    { code: 'PANCAKES', name: 'Pancakes' },
  ],
  dietTypes: [
    { code: 'VEGETARIAN', name: 'Vegetarian' },
    { code: 'VEGAN', name: 'Vegan' },
    { code: 'FASTING', name: 'Fasting' },
    { code: 'NON_FASTING', name: 'Non-fasting' },
    { code: 'CHRONO', name: 'Chrono' },
    { code: 'PESCATARIAN', name: 'Pescatarian' },
  ],
  preparationTypes: [
    { code: 'BOIL', name: 'Boiling' },
    { code: 'BAKE', name: 'Baking' },
    { code: 'FRY', name: 'Frying' },
    { code: 'SAUTE', name: 'Sautéing' },
    { code: 'GRILL', name: 'Grilling' },
    { code: 'BREAD', name: 'Breading' },
    { code: 'STEAM', name: 'Steaming' },
    { code: 'NO_HEAT', name: 'No heat' },
    { code: 'OTHER', name: 'Other' },
  ],
  units: [
    { code: 'G', name: 'g' },
    { code: 'KG', name: 'kg' },
    { code: 'ML', name: 'ml' },
    { code: 'L', name: 'l' },
    { code: 'PCS', name: 'pcs' },
    { code: 'TSP', name: 'tsp' },
    { code: 'TBSP', name: 'tbsp' },
  ],
  ingredients: [
    { id: 1, name: 'Boneless chicken breast', brand: null, category: 'Meat', defaultUnitCode: 'G', allergens: [] },
    { id: 2, name: 'Orzo', brand: null, category: 'Grains', defaultUnitCode: 'G', allergens: ['Gluten'] },
    { id: 3, name: 'Chicken stock', brand: null, category: 'Meat', defaultUnitCode: 'ML', allergens: [] },
    { id: 4, name: 'Lemon', brand: null, category: 'Fruit', defaultUnitCode: 'PCS', allergens: [] },
    { id: 5, name: 'Garlic', brand: null, category: 'Vegetables', defaultUnitCode: 'PCS', allergens: [] },
    { id: 6, name: 'Olive oil', brand: null, category: 'Spices', defaultUnitCode: 'ML', allergens: [] },
    { id: 7, name: 'Parmesan', brand: null, category: 'Dairy', defaultUnitCode: 'G', allergens: ['Milk'] },
    { id: 8, name: 'Baby spinach', brand: null, category: 'Vegetables', defaultUnitCode: 'G', allergens: [] },
    { id: 9, name: 'Cream', brand: null, category: 'Dairy', defaultUnitCode: 'ML', allergens: ['Milk'] },
    { id: 10, name: 'Pasta', brand: null, category: 'Grains', defaultUnitCode: 'G', allergens: ['Gluten'] },
    { id: 11, name: 'Salmon', brand: null, category: 'Fish', defaultUnitCode: 'G', allergens: [] },
    { id: 12, name: 'Yogurt', brand: null, category: 'Dairy', defaultUnitCode: 'G', allergens: ['Milk'] },
    { id: 13, name: 'Banana', brand: null, category: 'Fruit', defaultUnitCode: 'PCS', allergens: [] },
    { id: 14, name: 'Flour', brand: null, category: 'Grains', defaultUnitCode: 'G', allergens: ['Gluten'] },
    { id: 15, name: 'Milk', brand: null, category: 'Dairy', defaultUnitCode: 'ML', allergens: ['Milk'] },
    { id: 16, name: 'Egg', brand: null, category: 'Dairy', defaultUnitCode: 'PCS', allergens: [] },
    { id: 17, name: 'Salt', brand: null, category: 'Spices', defaultUnitCode: 'G', allergens: [] },
    { id: 18, name: 'Black pepper', brand: null, category: 'Spices', defaultUnitCode: 'G', allergens: [] },
    { id: 19, name: 'Peanut butter', brand: 'Kikiriki Krem', category: 'Nuts', defaultUnitCode: 'G', allergens: ['Peanut'] },
    { id: 20, name: 'Sour cream', brand: 'Imlek', category: 'Dairy', defaultUnitCode: 'G', allergens: ['Milk'] },
  ],
};

@Injectable({ providedIn: 'root' })
export class RecipeFormApi {
  getOptions(): Observable<RecipeFormOptions> {
    return of(PREVIEW_OPTIONS);
  }
}
