import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

import { RecipeCard } from '../../core/models/recipe.models';
import { MediaSource } from '../../shared/components/file-preview/file-preview';
import { RecipeFormValue } from './recipe-form';
import { RecipeFormOptions, RecipeRequest } from './recipe-form.models';

@Injectable({ providedIn: 'root' })
export class RecipeFormApi {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = '/api/users/me/recipes';

  getOptions(): Observable<RecipeFormOptions> {
    return this.http.get<RecipeFormOptions>(`${this.baseUrl}/form-options`);
  }

  getRecipe(id: string): Observable<RecipeRequest> {
    return this.http.get<RecipeRequest>(`${this.baseUrl}/${encodeURIComponent(id)}`);
  }

  create(value: RecipeFormValue): Observable<RecipeCard> {
    return this.http.post<RecipeCard>(this.baseUrl, toRequestBody(value));
  }

  /** Sends the whole recipe; stored media that are left out of it are deleted. */
  update(id: string, value: RecipeFormValue): Observable<RecipeCard> {
    return this.http.put<RecipeCard>(`${this.baseUrl}/${encodeURIComponent(id)}`, toRequestBody(value));
  }
}

const isStored = (source: MediaSource): source is string => typeof source === 'string';
const isNew = (source: MediaSource): source is File => typeof source !== 'string';

/** Sends the recipe as JSON, with stored media as paths, and every new photo or video as its own part. */
function toRequestBody({ basics, ingredients, steps, media }: RecipeFormValue): FormData {
  const videoFile = media.videoSource === 'file' ? media.videoFile : null;
  const recipe: RecipeRequest = {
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
      photoCount: photos.filter(isNew).length,
      existingPhotos: photos.filter(isStored),
    })),
    videoUrl: media.videoSource === 'link' && media.videoUrl.trim() ? media.videoUrl.trim() : null,
    country: media.country,
    region: media.region,
    city: media.city,
    story: media.story,
    existingCover: media.cover !== null && isStored(media.cover) ? media.cover : null,
    existingGallery: media.gallery.filter(isStored),
    existingVideo: videoFile !== null && isStored(videoFile) ? videoFile : null,
  };

  const body = new FormData();
  body.append('recipe', new Blob([JSON.stringify(recipe)], { type: 'application/json' }));
  if (media.cover !== null && isNew(media.cover)) {
    body.append('cover', media.cover);
  }
  media.gallery.filter(isNew).forEach((photo) => body.append('gallery', photo));
  steps.forEach((step) => step.photos.filter(isNew).forEach((photo) => body.append('stepPhotos', photo)));
  if (videoFile !== null && isNew(videoFile)) {
    body.append('video', videoFile);
  }
  return body;
}
