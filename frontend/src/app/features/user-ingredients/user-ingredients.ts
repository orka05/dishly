import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Component, computed, inject, signal } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { firstValueFrom, forkJoin } from 'rxjs';
import { AuthSession } from '../../core/services/auth-session';
import { SiteNavigation } from '../../layout/site-navigation/site-navigation';

interface IngredientInput {
  ingredientId: number;
  brand: string | null;
  quantity: number | null;
  unitCode: string | null;
  expiresOn: string | null;
}

interface UserIngredient extends IngredientInput {
  name: string;
  catalogBrand: string | null;
}

interface CatalogIngredient {
  id: number;
  name: string;
  brand: string | null;
  category: string;
}

interface MeasurementUnit {
  code: string;
  name: string;
}

@Component({
  selector: 'app-user-ingredients',
  imports: [ReactiveFormsModule, SiteNavigation],
  templateUrl: './user-ingredients.html',
  styleUrls: ['../recipe-form/recipe-form-fields.css', './user-ingredients.css'],
})
export class UserIngredients {
  private readonly http = inject(HttpClient);
  private readonly session = inject(AuthSession);
  private readonly url = '/api/users/me/ingredients';
  protected readonly canViewInventory = computed(() => this.session.user()?.role === 'USER');

  protected readonly inventory = rxResource({
    params: () => this.canViewInventory() ? this.session.user()?.id : undefined,
    stream: () => this.http.get<UserIngredient[]>(this.url),
  });
  protected readonly options = rxResource({
    params: () => this.canViewInventory() ? this.session.user()?.id : undefined,
    stream: () => forkJoin({
      ingredients: this.http.get<CatalogIngredient[]>('/api/users/me/category-suggestions/ingredients'),
      units: this.http.get<MeasurementUnit[]>(this.url + '/units'),
    }),
  });

  protected readonly listQuery = signal('');
  protected readonly catalogQuery = signal('');
  protected readonly catalogOpen = signal(false);
  protected readonly activeCatalogIndex = signal(0);
  protected readonly editing = signal<UserIngredient | null>(null);
  protected readonly removing = signal<UserIngredient | null>(null);
  protected readonly busy = signal(false);
  protected readonly error = signal('');
  protected readonly status = signal('');

  protected readonly form = new FormGroup({
    ingredientId: new FormControl<number | null>(null, Validators.required),
    brand: new FormControl('', { nonNullable: true, validators: Validators.maxLength(120) }),
    quantity: new FormControl<number | null>(null, [
      Validators.min(0.001),
      Validators.max(999999999.999),
      Validators.pattern(/^\d+(\.\d{1,3})?$/),
    ]),
    unitCode: new FormControl('', { nonNullable: true }),
    expiresOn: new FormControl('', { nonNullable: true }),
  });

  protected readonly visibleEntries = computed(() => {
    const query = this.listQuery().trim().toLowerCase();
    return (this.inventory.hasValue() ? this.inventory.value() : [])
      .filter((entry) => entry.name.toLowerCase().includes(query));
  });

  protected readonly catalogMatches = computed(() => {
    const query = this.catalogQuery().trim().toLowerCase();
    if (!query || !this.catalogOpen()) return [];
    return (this.options.hasValue() ? this.options.value().ingredients : [])
      .filter(({ name, brand }) => `${name} ${brand ?? ''}`.toLowerCase().includes(query))
      .slice(0, 8);
  });

  protected searchCatalog(query: string): void {
    this.catalogQuery.set(query);
    this.form.controls.ingredientId.setValue(null);
    this.activeCatalogIndex.set(0);
    this.catalogOpen.set(true);
  }

  protected chooseIngredient(ingredient: CatalogIngredient): void {
    this.form.controls.ingredientId.setValue(ingredient.id);
    this.catalogQuery.set(ingredient.name + (ingredient.brand ? ` (${ingredient.brand})` : ''));
    this.catalogOpen.set(false);
  }

  protected onCatalogKeydown(event: KeyboardEvent): void {
    const matches = this.catalogMatches();
    if (event.key === 'Escape') {
      this.catalogOpen.set(false);
    } else if (matches.length && (event.key === 'ArrowDown' || event.key === 'ArrowUp')) {
      event.preventDefault();
      const step = event.key === 'ArrowDown' ? 1 : -1;
      this.activeCatalogIndex.update((index) => (index + step + matches.length) % matches.length);
    } else if (matches.length && event.key === 'Enter') {
      event.preventDefault();
      this.chooseIngredient(matches[this.activeCatalogIndex()]);
    }
  }

  protected formatUnit(code: string): string {
    return this.options.hasValue()
      ? this.options.value().units.find((unit) => unit.code === code)?.name ?? code
      : code;
  }

  protected startEdit(entry: UserIngredient): void {
    this.editing.set(entry);
    this.removing.set(null);
    this.clearFeedback();
    this.catalogQuery.set(entry.name + (entry.catalogBrand ? ` (${entry.catalogBrand})` : ''));
    this.catalogOpen.set(false);
    this.form.reset({
      ingredientId: entry.ingredientId,
      brand: entry.brand ?? '',
      quantity: entry.quantity,
      unitCode: entry.unitCode ?? '',
      expiresOn: entry.expiresOn ?? '',
    });
  }

  protected resetForm(): void {
    this.editing.set(null);
    this.catalogQuery.set('');
    this.catalogOpen.set(false);
    this.form.reset();
    this.clearFeedback();
  }

  protected async save(): Promise<void> {
    if (this.busy()) return;
    this.form.markAllAsTouched();
    const { ingredientId, brand, quantity, unitCode, expiresOn } = this.form.getRawValue();
    if (this.form.invalid || ingredientId === null) return;

    const input: IngredientInput = {
      ingredientId, brand: brand.trim() || null, quantity,
      unitCode: unitCode || null, expiresOn: expiresOn || null,
    };
    const current = this.editing();
    this.removing.set(null);
    this.busy.set(true);
    this.clearFeedback();
    try {
      await firstValueFrom(current
        ? this.http.put<UserIngredient>(this.url + '/' + current.ingredientId, input)
        : this.http.post<UserIngredient>(this.url, input));
      this.resetForm();
      this.inventory.reload();
      this.status.set(current ? 'Ingredient updated.' : 'Ingredient added.');
    } catch (error) {
      this.showError(error, 'Could not save the ingredient.', 'This ingredient is already in your list.');
    } finally {
      this.busy.set(false);
    }
  }

  protected requestRemoval(entry: UserIngredient | null): void {
    this.removing.set(entry);
    this.clearFeedback();
  }

  protected async remove(entry: UserIngredient): Promise<void> {
    if (this.busy()) return;
    this.busy.set(true);
    this.clearFeedback();
    try {
      await firstValueFrom(this.http.delete<void>(this.url + '/' + entry.ingredientId));
      if (this.editing()?.ingredientId === entry.ingredientId) this.resetForm();
      this.removing.set(null);
      this.inventory.reload();
      this.status.set('Ingredient removed.');
    } catch (error) {
      this.showError(error, 'Could not remove the ingredient.');
    } finally {
      this.busy.set(false);
    }
  }

  private clearFeedback(): void {
    this.error.set('');
    this.status.set('');
  }

  private showError(error: unknown, fallback: string, conflict?: string): void {
    if (error instanceof HttpErrorResponse && error.status === 404) {
      this.inventory.reload();
      this.resetForm();
      this.removing.set(null);
      this.error.set('This ingredient is no longer in your list.');
    } else if (error instanceof HttpErrorResponse && error.status === 409 && conflict) {
      this.error.set(conflict);
    } else if (error instanceof HttpErrorResponse && error.status === 400) {
      this.error.set('Check the ingredient and its optional details, then try again.');
    } else {
      this.error.set(fallback + ' Try again.');
    }
  }
}
