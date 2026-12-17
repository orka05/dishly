import { Component, input } from '@angular/core';

import { FilePreview, MediaSource } from '../../../shared/components/file-preview/file-preview';

export interface RecipePreviewData {
  title: string;
  cover: MediaSource | null;
  tags: string[];
  totalMinutes: number | null;
  servings: number | null;
  allergens: string[];
  ingredientCount: number;
  stepCount: number;
  photoCount: number;
  origin: string;
}

/** Shows how the recipe card will look while the form is being filled in. */
@Component({
  selector: 'app-recipe-preview',
  imports: [FilePreview],
  templateUrl: './recipe-preview.html',
  styleUrl: './recipe-preview.css',
})
export class RecipePreview {
  readonly recipe = input.required<RecipePreviewData>();
}
