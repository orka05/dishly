import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';

import {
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

  getMarkers(source: MapSource) {
    return this.http.get<RecipeMarker[]>(this.baseUrl + '/map', { params: { source } });
  }

  getPantryRecipes() {
    return this.http.get<PantryRecipes>(this.baseUrl + '/from-my-ingredients');
  }
}
