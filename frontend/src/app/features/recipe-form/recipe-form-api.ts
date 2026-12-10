import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

import { RecipeCard } from '../../core/models/recipe.models';
import { RecipeFormValue } from './recipe-form';
import { CreateRecipeRequest, RecipeFormOptions } from './recipe-form.models';

@Injectable({ providedIn: 'root' })
export class RecipeFormApi {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = '/api/users/me/recipes';

  getOptions(): Observable<RecipeFormOptions> {
    return this.http.get<RecipeFormOptions>(`${this.baseUrl}/form-options`);
  }

  /** Sends the recipe data as JSON and every photo or video as its own multipart part. */
  create({ basics, ingredients, steps, media }: RecipeFormValue): Observable<RecipeCard> {
    const recipe: CreateRecipeRequest = {
      title: basics.title,
      mealTypeCode: basics.mealType,
      dishTypeCode: basics.dishType,
      dietTypeCode: basics.dietType,
      servings: basics.servings ?? 0,
      totalMinutes: basics.totalMinutes ?? 0,
      ingredients: ingredients.map(({ ingredientId, quantity, unitCode, notes }) => ({
        ingredientId,
        quantity,
        unitCode,
        notes,
      })),
      steps: steps.map(({ title, instructions, preparationType, durationMinutes, photos }) => ({
        title,
        instructions,
        preparationTypeCode: preparationType,
        durationMinutes,
        photoCount: photos.length,
      })),
      videoUrl: media.videoSource === 'link' && media.videoUrl.trim() ? media.videoUrl.trim() : null,
      country: media.country,
      region: media.region,
      city: media.city,
      story: media.story,
    };

    const body = new FormData();
    body.append('recipe', new Blob([JSON.stringify(recipe)], { type: 'application/json' }));
    if (media.cover) {
      body.append('cover', media.cover);
    }
    media.gallery.forEach((photo) => body.append('gallery', photo));
    steps.forEach((step) => step.photos.forEach((photo) => body.append('stepPhotos', photo)));
    if (media.videoSource === 'file' && media.videoFile) {
      body.append('video', media.videoFile);
    }
    return this.http.post<RecipeCard>(this.baseUrl, body);
  }
}
