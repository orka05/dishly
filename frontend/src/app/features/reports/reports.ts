import { Subject } from 'rxjs';
import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';

export interface Target {
  kind: 'RECIPE' | 'PHOTO';
  reference: string;
}

export type Photo =
  | { kind: 'PHOTO'; recipeId: number; authorId: number; reference: string; title: string }
  | { kind: 'AVATAR'; reference: string; title: string };
export type ReportSelection =
  | Photo
  | {
      kind: 'RECIPE';
      recipeId: number;
      reference: string;
      title: string;
      cover: string;
    };

export interface ContentReport {
  kind: ReportSelection['kind'];
  reference: string;
  id: number;
  recipeId: number | null;
  targetTitle: string;
  reason: string;
  createdAt: string;
  status: 'NEW' | 'ACCEPTED' | 'REJECTED' | 'WITHDRAWN';
}

export const labels = { RECIPE: 'Recipe', PHOTO: 'Photo', AVATAR: 'Profile photo' };
const endpoint = '/api/users/me/reports';

@Injectable({ providedIn: 'root' })
export class Reports {
  private readonly http = inject(HttpClient);

  readonly open = new Subject<ReportSelection>();

  targets(recipeId: number) {
    return this.http.get<Target[]>(endpoint + '/targets/' + recipeId);
  }

  create(item: ReportSelection, reason: string) {
    if (item.kind === 'AVATAR') {
      return this.http.post<ContentReport>(endpoint + '/avatar', {
        username: item.title,
        reference: item.reference,
        reason,
      });
    }
    const { recipeId, kind, reference } = item;
    return this.http.post<ContentReport>(endpoint, { recipeId, kind, reference, reason });
  }

  list() {
    return this.http.get<ContentReport[]>(endpoint);
  }

  withdraw(id: number) {
    return this.http.patch<ContentReport>(endpoint + '/' + id + '/withdraw', {});
  }
}
