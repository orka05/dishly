import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, forkJoin } from 'rxjs';
import {
  ShoppingItemInput,
  ShoppingList,
  ShoppingListInput,
  ShoppingOptions,
} from '../models/shopping-list.models';

@Injectable({ providedIn: 'root' })
export class ShoppingListApi {
  private readonly http = inject(HttpClient);
  private readonly url = '/api/users/me/shopping-lists';

  active(): Observable<ShoppingList[]> {
    return this.http.get<ShoppingList[]>(this.url);
  }

  options(): Observable<ShoppingOptions> {
    return forkJoin({
      ingredients: this.http.get<ShoppingOptions['ingredients']>(
        '/api/users/me/category-suggestions/ingredients',
      ),
      units: this.http.get<ShoppingOptions['units']>('/api/users/me/ingredients/units'),
    });
  }

  create(input: ShoppingListInput) {
    return this.http.post<ShoppingList>(this.url, input);
  }

  update(id: number, input: ShoppingListInput) {
    return this.http.put<ShoppingList>(`${this.url}/${id}`, input);
  }

  addItem(id: number, input: ShoppingItemInput) {
    return this.http.post<ShoppingList>(`${this.url}/${id}/items`, input);
  }

  updateItem(id: number, itemId: number, input: ShoppingItemInput) {
    return this.http.put<ShoppingList>(`${this.url}/${id}/items/${itemId}`, input);
  }

  removeItem(id: number, itemId: number) {
    return this.http.delete<ShoppingList>(`${this.url}/${id}/items/${itemId}`);
  }

  setPurchased(id: number, itemId: number, purchased: boolean) {
    return this.http.patch<ShoppingList>(`${this.url}/${id}/items/${itemId}`, { purchased });
  }

  purchaseAll(id: number) {
    return this.http.patch<ShoppingList>(`${this.url}/${id}/purchase-all`, {});
  }
}
