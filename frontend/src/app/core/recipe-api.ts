import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';

import {
  MapArea,
  MapSource,
  PantryRecipes,
  RecipeCard,
  RecipeDetails,
  RecipeMarker,
} from './models/recipe.models';

@Injectable({ providedIn: 'root' })
export class RecipeApi {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = '/api/dishly/recipe';

  getCards(sort: 'rating' | 'newest') {
    const url = sort === 'rating' ? this.baseUrl + '/rated' : this.baseUrl;
    return this.http.get<RecipeCard[]>(url);
  }

  getDetails(id: string) {
    return this.http.get<RecipeDetails>(this.baseUrl + '/' + encodeURIComponent(id));
  }

  getMapAreas() {
    return this.http.get<MapArea[]>(this.baseUrl + '/map/areas');
  }

  getMarkers(source: MapSource, area: MapArea | null = null) {
    const params: Record<string, string> = { source };
    if (area?.country) params['country'] = area.country;
    if (area?.region) params['region'] = area.region;
    return this.http.get<RecipeMarker[]>(this.baseUrl + '/map', { params });
  }

  getPantryRecipes() {
    return this.http.get<PantryRecipes>(this.baseUrl + '/from-my-ingredients');
  }
}
