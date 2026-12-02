import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import {
  Catalog,
  CatalogEntry,
  CatalogIngredient,
  CatalogItem,
  CategorySuggestion,
} from './admin-catalog.models';

@Injectable({ providedIn: 'root' })
export class AdminCatalogApi {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = '/api/admin/catalogs';
  private readonly options = { headers: { 'X-Requested-With': 'XMLHttpRequest' } };
  listSuggestions(): Observable<CategorySuggestion[]> {
    return this.http.get<CategorySuggestion[]>(`${this.baseUrl}/suggestions`, this.options);
  }

  reviewSuggestion(id: string, decision: 'approve' | 'reject', name: string): Observable<void> {
    return this.http.post<void>(
      `${this.baseUrl}/suggestions/${encodeURIComponent(id)}/${decision}`,
      decision === 'approve' ? { name } : null,
      this.options,
    );
  }

  list(catalog: Catalog): Observable<CatalogItem[]> {
    return this.http.get<CatalogItem[]>(`${this.baseUrl}/${catalog}`, this.options);
  }

  ingredients(allergenCode?: string): Observable<CatalogIngredient[]> {
    return this.http.get<CatalogIngredient[]>(`${this.baseUrl}/allergens/ingredients`, {
      ...this.options,
      params: allergenCode === undefined ? {} : { allergenCode },
    });
  }

  create(catalog: Catalog, name: string, ingredientIds?: number[]): Observable<CatalogEntry> {
    return this.http.post<CatalogEntry>(
      `${this.baseUrl}/${catalog}`,
      { name, ingredientIds },
      this.options,
    );
  }

  update(
    catalog: Catalog,
    code: string,
    name: string,
    ingredientIds?: number[],
    targetCatalog?: Catalog,
  ): Observable<CatalogEntry> {
    return this.http.put<CatalogEntry>(
      this.entryUrl(catalog, code),
      { name, ingredientIds, targetCatalog },
      this.options,
    );
  }

  delete(catalog: Catalog, code: string): Observable<void> {
    return this.http.delete<void>(this.entryUrl(catalog, code), this.options);
  }

  private entryUrl(catalog: Catalog, code: string): string {
    return `${this.baseUrl}/${catalog}/${encodeURIComponent(code)}`;
  }
}
