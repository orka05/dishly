import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Component, ElementRef, computed, inject, signal, viewChild } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { firstValueFrom } from 'rxjs';

interface IngredientOption {
  id: number;
  name: string;
  brand: string | null;
  category: string;
}

@Component({
  selector: 'app-category-suggestion-form',
  imports: [ReactiveFormsModule],
  templateUrl: './category-suggestion-form.html',
  styleUrls: ['../recipe-form/recipe-form-fields.css', './category-suggestion-form.css'],
})
export class CategorySuggestionForm {
  private readonly http = inject(HttpClient);
  private readonly url = '/api/users/me/category-suggestions';
  private readonly dialog = viewChild.required<ElementRef<HTMLDialogElement>>('dialog');
  private readonly opened = signal(false);

  protected readonly ingredients = rxResource({
    params: () => (this.opened() ? true : undefined),
    stream: () => this.http.get<IngredientOption[]>(`${this.url}/ingredients`),
  });
  protected readonly ingredientQuery = signal('');
  protected readonly ingredientLabel = signal('');
  protected readonly ingredientPickerOpen = signal(false);
  protected readonly activeIngredientIndex = signal(-1);
  protected readonly matchingIngredients = computed(() => {
    const query = this.ingredientQuery().trim().toLocaleLowerCase();
    const ingredients = this.ingredients.hasValue() ? this.ingredients.value() : [];
    return query
      ? ingredients.filter(({ name, brand, category }) =>
          `${name} ${brand ?? ''} ${category}`.toLocaleLowerCase().includes(query),
        )
      : ingredients;
  });
  protected readonly form = new FormGroup({
    ingredientId: new FormControl<number | null>(null, Validators.required),
    name: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, Validators.maxLength(120)],
    }),
    explanation: new FormControl('', { nonNullable: true }),
  });
  protected readonly saving = signal(false);
  protected readonly sent = signal(false);
  protected readonly error = signal('');

  open(): void {
    this.closeIngredientPicker();
    this.sent.set(false);
    this.error.set('');
    this.opened.set(true);
    this.dialog().nativeElement.showModal();
  }

  protected close(): void {
    if (!this.saving()) this.dialog().nativeElement.close();
  }

  protected onCancel(event: Event): void {
    if (this.saving()) event.preventDefault();
  }

  protected searchIngredients(query: string): void {
    this.ingredientLabel.set('');
    this.ingredientQuery.set(query);
    this.form.controls.ingredientId.reset();
    this.activeIngredientIndex.set(-1);
    this.ingredientPickerOpen.set(true);
  }

  protected chooseIngredient(ingredient: IngredientOption): void {
    this.form.controls.ingredientId.setValue(ingredient.id);
    this.ingredientQuery.set('');
    this.ingredientLabel.set(ingredient.name + (ingredient.brand ? ` (${ingredient.brand})` : ''));
    this.closeIngredientPicker();
  }

  protected closeIngredientPicker(): void {
    this.ingredientPickerOpen.set(false);
    this.activeIngredientIndex.set(-1);
  }

  protected onIngredientKeydown(event: KeyboardEvent): void {
    if (event.key === 'Escape' && this.ingredientPickerOpen()) {
      event.preventDefault();
      this.closeIngredientPicker();
      return;
    }
    const results = this.matchingIngredients();
    if (event.key === 'Enter' && this.ingredientPickerOpen()) {
      event.preventDefault();
      const ingredient = results[this.activeIngredientIndex()];
      if (ingredient) this.chooseIngredient(ingredient);
    } else if (event.key === 'ArrowDown' || event.key === 'ArrowUp') {
      event.preventDefault();
      this.ingredientPickerOpen.set(true);
      if (!results.length) return;
      const index = this.activeIngredientIndex();
      const next =
        event.key === 'ArrowDown'
          ? (index + 1) % results.length
          : index <= 0
            ? results.length - 1
            : index - 1;
      this.activeIngredientIndex.set(next);
      (event.currentTarget as HTMLInputElement).ownerDocument
        .getElementById(`suggestion-ingredient-${results[next].id}`)
        ?.scrollIntoView({ block: 'nearest' });
    }
  }

  protected async submit(): Promise<void> {
    const { ingredientId, name, explanation } = this.form.getRawValue();
    if (this.saving() || this.form.invalid || !name.trim() || ingredientId === null) return;

    this.saving.set(true);
    this.error.set('');
    this.sent.set(false);
    try {
      await firstValueFrom(
        this.http.post<void>(this.url, {
          ingredientId,
          name: name.trim(),
          explanation: explanation.trim(),
        }),
      );
      this.form.reset();
      this.ingredientQuery.set('');
      this.ingredientLabel.set('');
      this.sent.set(true);
    } catch (error) {
      if (error instanceof HttpErrorResponse && error.status === 404) {
        this.form.controls.ingredientId.reset();
        this.ingredientQuery.set('');
        this.ingredientLabel.set('');
        this.ingredients.reload();
        this.error.set('That ingredient is no longer available. Choose another ingredient.');
      } else {
        this.error.set('Could not send your suggestion. Try again.');
      }
    } finally {
      this.saving.set(false);
    }
  }
}
