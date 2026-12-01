import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { Catalog, CatalogEntry } from './admin-catalog.models';

@Injectable({ providedIn: 'root' })
export class AdminCatalogApi {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = '/api/admin/catalogs';
  private readonly options = { headers: { 'X-Requested-With': 'XMLHttpRequest' } };

  list(catalog: Catalog): Observable<CatalogEntry[]> {
    return this.http.get<CatalogEntry[]>(`${this.baseUrl}/${catalog}`, this.options);
  }

  create(catalog: Catalog, name: string): Observable<CatalogEntry> {
    return this.http.post<CatalogEntry>(`${this.baseUrl}/${catalog}`, { name }, this.options);
  }

  update(catalog: Catalog, code: string, name: string): Observable<CatalogEntry> {
    return this.http.put<CatalogEntry>(this.entryUrl(catalog, code), { name }, this.options);
  }

  delete(catalog: Catalog, code: string): Observable<void> {
    return this.http.delete<void>(this.entryUrl(catalog, code), this.options);
  }

  private entryUrl(catalog: Catalog, code: string): string {
    return `${this.baseUrl}/${catalog}/${encodeURIComponent(code)}`;
  }
}
