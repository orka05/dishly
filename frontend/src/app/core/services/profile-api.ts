import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

import { LocationOption, UpdateProfileRequest, UserProfile } from '../models/profile.models';
import { RecipeCard } from '../models/recipe.models';

@Injectable({ providedIn: 'root' })
export class ProfileApi {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = '/api/users';

  getProfile(username: string): Observable<UserProfile> {
    return this.http.get<UserProfile>(`${this.baseUrl}/${encodeURIComponent(username)}`);
  }

  getFavorites(): Observable<RecipeCard[]> {
    return this.http.get<RecipeCard[]>(`${this.baseUrl}/me/favorites`);
  }

  addFavorite(recipeId: number): Observable<void> {
    return this.http.put<void>(`${this.baseUrl}/me/favorites/${recipeId}`, null);
  }

  removeFavorite(recipeId: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/me/favorites/${recipeId}`);
  }

  updateProfile(request: UpdateProfileRequest): Observable<UserProfile> {
    return this.http.put<UserProfile>(`${this.baseUrl}/me`, request);
  }

  uploadAvatar(file: File): Observable<UserProfile> {
    const body = new FormData();
    body.append('file', file);
    return this.http.post<UserProfile>(`${this.baseUrl}/me/avatar`, body);
  }

  removeAvatar(): Observable<UserProfile> {
    return this.http.delete<UserProfile>(`${this.baseUrl}/me/avatar`);
  }

  deleteRecipe(recipeId: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/me/recipes/${recipeId}`);
  }

  getLocations(): Observable<LocationOption[]> {
    return this.http.get<LocationOption[]>('/api/locations');
  }
}
