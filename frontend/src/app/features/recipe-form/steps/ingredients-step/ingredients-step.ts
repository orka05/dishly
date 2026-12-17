import { Component, computed, input, signal } from '@angular/core';
import { ReactiveFormsModule } from '@angular/forms';

import { SHORT_TEXT_MAX_LENGTH, RecipeForm, createIngredientRow, fieldError } from '../../recipe-form';
import { IngredientOption, RecipeFormOptions } from '../../recipe-form.models';

const MAX_RESULTS = 8;

@Component({
  selector: 'app-ingredients-step',
  imports: [ReactiveFormsModule],
  templateUrl: './ingredients-step.html',
  styleUrls: ['../../recipe-form-fields.css', './ingredients-step.css'],
})
export class IngredientsStep {
  readonly rows = input.required<RecipeForm['controls']['ingredients']>();
  readonly options = input.required<RecipeFormOptions>();
  /** Allergens of the chosen ingredients, calculated by the page. */
  readonly allergens = input<string[]>([]);

  protected readonly error = fieldError;
  protected readonly textMaxLength = SHORT_TEXT_MAX_LENGTH;
  protected readonly query = signal('');
  protected readonly activeIndex = signal(0);
  protected readonly ingredientsById = computed(
    () => new Map(this.options().ingredients.map((ingredient) => [ingredient.id, ingredient])),
  );

  protected results(): IngredientOption[] {
    const term = this.query().trim().toLowerCase();
    if (!term) {
      return [];
    }
    const chosen = new Set(this.rows().controls.map((row) => row.controls.ingredientId.value));
    return this.options()
      .ingredients.filter(
        ({ id, name, brand }) =>
          !chosen.has(id) && `${name} ${brand ?? ''}`.toLowerCase().includes(term),
      )
      .slice(0, MAX_RESULTS);
  }

  protected search(term: string): void {
    this.query.set(term);
    this.activeIndex.set(0);
  }

  protected onSearchKeydown(event: KeyboardEvent): void {
    const results = this.results();
    if (event.key === 'ArrowDown' || event.key === 'ArrowUp') {
      event.preventDefault();
      const step = event.key === 'ArrowDown' ? 1 : -1;
      this.activeIndex.update((index) => (index + step + results.length) % Math.max(results.length, 1));
    } else if (event.key === 'Enter') {
      event.preventDefault();
      const ingredient = results[this.activeIndex()];
      if (ingredient) {
        this.add(ingredient);
      }
    } else if (event.key === 'Escape') {
      this.search('');
    }
  }

  protected add(ingredient: IngredientOption): void {
    this.rows().push(createIngredientRow(ingredient.id, ingredient.defaultUnitCode));
    this.search('');
  }

  protected remove(index: number): void {
    this.rows().removeAt(index);
    this.rows().markAsTouched();
  }
}
