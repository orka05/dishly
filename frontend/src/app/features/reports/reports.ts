import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';

export interface Target {
  kind: 'RECIPE' | 'PHOTO';
  reference: string;
}

export interface ContentReport extends Target {
  id: number;
  recipeId: number;
  recipeTitle: string;
  reason: string;
  createdAt: string;
  status: 'NEW' | 'ACCEPTED' | 'REJECTED' | 'WITHDRAWN';
}

export const labels = { RECIPE: 'Recipe', PHOTO: 'Photo' };
const endpoint = '/api/users/me/reports';

@Injectable({ providedIn: 'root' })
export class Reports {
  private readonly http = inject(HttpClient);

  targets(recipeId: number) {
    return this.http.get<Target[]>(endpoint + '/targets/' + recipeId);
  }

  create(recipeId: number, { kind, reference }: Target, reason: string) {
    return this.http.post<ContentReport>(endpoint, { recipeId, kind, reference, reason });
  }

  list() {
    return this.http.get<ContentReport[]>(endpoint);
  }

  withdraw(id: number) {
    return this.http.patch<ContentReport>(endpoint + '/' + id + '/withdraw', {});
  }
}
