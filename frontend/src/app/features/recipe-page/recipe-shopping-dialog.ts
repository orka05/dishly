import { DecimalPipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import {
  Component,
  DestroyRef,
  ElementRef,
  afterNextRender,
  computed,
  inject,
  input,
  linkedSignal,
  output,
  signal,
  viewChild,
} from '@angular/core';
import { rxResource, takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormsModule } from '@angular/forms';
import { firstValueFrom } from 'rxjs';

import { RecipeDetails } from '../../core/models/recipe.models';
import { ShoppingList } from '../../core/models/shopping-list.models';
import { ShoppingListApi } from '../../core/services/shopping-list-api';

@Component({
  selector: 'app-recipe-shopping-dialog',
  imports: [DecimalPipe, FormsModule],
  templateUrl: './recipe-shopping-dialog.html',
  styleUrl: './recipe-shopping-dialog.css',
})
export class RecipeShoppingDialog {
  readonly recipeId = input.required<number>();
  readonly title = input.required<string>();
  readonly ingredients = input.required<RecipeDetails['ingredients']>();
  readonly servings = input.required<number>();
  readonly closed = output<ShoppingList | null>();

  private readonly api = inject(ShoppingListApi);
  private readonly destroyRef = inject(DestroyRef);
  private readonly dialog = viewChild.required<ElementRef<HTMLDialogElement>>('dialog');
  protected readonly options = rxResource({ stream: () => this.api.recipeOptions() });
  protected readonly busy = signal(false);
  protected readonly error = signal('');
  protected readonly listId = linkedSignal(() =>
    this.options.hasValue() ? (this.options.value().lists[0]?.id ?? 0) : 0,
  );
  protected readonly newName = linkedSignal(() => this.title().slice(0, 120));
  protected readonly rows = computed(() => {
    const inventory = new Set(
      this.options.hasValue()
        ? this.options.value().inventory.map((item) => item.ingredientId)
        : [],
    );
    return this.ingredients().map((ingredient) => ({
      ingredient,
      missing: !inventory.has(ingredient.id),
      selected: true,
      amount: null as number | null,
      unit: ingredient.defaultUnitCode,
    }));
  });

  protected readonly hasMissing = computed(() => this.rows().some((row) => row.missing));

  protected needsAmount() {
    return this.rows().some(
      (row) => row.selected && row.ingredient.quantity === null && !row.amount,
    );
  }

  constructor() {
    afterNextRender(() => this.dialog().nativeElement.showModal());
  }

  protected select(mode: 'all' | 'missing' | 'none') {
    for (const row of this.rows()) {
      row.selected = mode === 'all' || (mode === 'missing' && row.missing);
    }
  }

  protected selection() {
    return this.rows().filter((row) => row.selected);
  }

  protected async save() {
    if (this.busy() || !this.selection().length) return;
    this.busy.set(true);
    this.error.set('');
    try {
      const list = await firstValueFrom(
        this.api
          .addFromRecipe(this.recipeId(), {
            listId: this.listId() || null,
            newListName: this.listId() ? null : this.newName().trim(),
            servings: this.servings(),
            ingredients: this.selection().map(({ ingredient, amount, unit }) => ({
              position: ingredient.position,
              ingredientId: ingredient.id,
              quantity: ingredient.quantity === null ? amount : null,
              unitCode: ingredient.quantity === null ? unit : null,
            })),
          })
          .pipe(takeUntilDestroyed(this.destroyRef)),
        { defaultValue: null },
      );
      if (list) this.closed.emit(list);
    } catch (error) {
      if (error instanceof HttpErrorResponse && error.status === 404) {
        this.error.set(
          'This recipe or list is no longer available. Reopen the dialog to refresh the lists.',
        );
      } else if (error instanceof HttpErrorResponse && error.status === 409) {
        this.error.set(
          'The combined quantity is too large. Choose fewer servings or another list.',
        );
      } else {
        this.error.set('Could not add these ingredients. Check the amounts and try again.');
      }
    } finally {
      this.busy.set(false);
    }
  }
}
