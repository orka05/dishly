import { DatePipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Notifications } from '../../shared/notifications/notifications';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { AuthSession } from '../../core/services/auth-session';
import { AdminCatalogApi } from './admin-catalog-api';
import { Catalog, CatalogIngredient, CatalogItem, RecipeType } from './admin-catalog.models';
import { CategorySuggestions } from './category-suggestions';
import { AdminReports, ReportQueue } from './admin-reports';
import { CategorySuggestionsState } from './category-suggestions-state';

import { NotificationBell } from '../../shared/notifications/notification-center';

@Component({
  selector: 'app-admin-catalogs',
  imports: [NotificationBell, DatePipe, FormsModule, RouterLink, CategorySuggestions, AdminReports],
  providers: [CategorySuggestionsState, ReportQueue],
  templateUrl: './admin-catalogs.html',
  styleUrls: ['./admin-catalog-shell.css', './admin-catalogs.css', './admin-catalog-editor.css'],
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class AdminCatalogs {
  protected readonly section = signal<'catalog' | 'suggestions' | 'reports'>('catalog');
  protected readonly reports = inject(ReportQueue);
  private readonly api = inject(AdminCatalogApi);
  private readonly suggestionsState = inject(CategorySuggestionsState);
  protected readonly pendingSuggestionCount = this.suggestionsState.pendingCount;
  private readonly router = inject(Router);
  protected readonly session = inject(AuthSession);
  private readonly entries = signal<Partial<Record<Catalog, CatalogItem[]>>>({});
  private readonly collator = new Intl.Collator('sr-Latn', { sensitivity: 'base' });

  protected readonly groups = [
    {
      label: 'Recipe types',
      description: 'Meal, dish, diet & preparation',
      catalog: 'meal-types',
      add: 'Add type',
      search: 'Search recipe types by name…',
    },
    {
      label: 'Ingredient categories',
      description: 'Organize the ingredient database',
      catalog: 'ingredient-categories',
      add: 'Add category',
      search: 'Search categories by name…',
    },
    {
      label: 'Allergens',
      description: 'Labels for safer food choices',
      catalog: 'allergens',
      add: 'Add allergen',
      search: 'Search allergens by name…',
    },
  ] as const;
  protected readonly recipeTypes: ReadonlyArray<{ label: string; catalog: RecipeType }> = [
    { label: 'Meal type', catalog: 'meal-types' },
    { label: 'Dish type', catalog: 'dish-types' },
    { label: 'Diet type', catalog: 'diet-types' },
    { label: 'Preparation type', catalog: 'preparation-types' },
  ];
  protected readonly group = signal(0);
  protected readonly recipeFilter = signal<RecipeType | 'all'>('all');
  protected readonly usageFilter = signal<'all' | 'in-use' | 'unused'>('all');
  protected readonly activeGroup = computed(() => this.groups[this.group()]);
  protected readonly recipeTypeCounts = computed(() => {
    const entries = this.entries();
    return Object.fromEntries(
      this.recipeTypes.map(({ catalog }) => [catalog, entries[catalog]?.length]),
    );
  });
  protected readonly groupCounts = computed(() => {
    const entries = this.entries();
    const recipeCounts = Object.values(this.recipeTypeCounts());
    return [
      recipeCounts.every((count) => count !== undefined)
        ? recipeCounts.reduce((sum, count) => sum + count, 0)
        : undefined,
      entries['ingredient-categories']?.length,
      entries.allergens?.length,
    ];
  });
  protected readonly busy = signal(false);
  protected readonly error = signal('');
  protected readonly dialogError = signal('');
  protected readonly search = signal('');
  protected readonly ascending = signal(true);
  protected readonly page = signal(1);
  protected readonly pageSizes = [8, 16, 24];
  protected readonly pageSize = signal(this.pageSizes[0]);
  protected readonly matching = computed(() => {
    const term = this.search().trim().toLocaleLowerCase('sr-Latn');
    const recipeFilter = this.recipeFilter();
    const usageFilter = this.usageFilter();
    const entries = this.entries();
    const viewingRecipeTypes = this.group() === 0;
    const catalogs = viewingRecipeTypes
      ? this.recipeTypes.filter(({ catalog }) => recipeFilter === 'all' || catalog === recipeFilter)
      : [this.activeGroup()];
    const filterByUsage = !viewingRecipeTypes && usageFilter !== 'all';
    const sortDirection = this.ascending() ? 1 : -1;

    return catalogs
      .flatMap(({ catalog, label }) =>
        (entries[catalog] ?? []).map((entry) => ({ ...entry, catalog, label })),
      )
      .filter(
        ({ name, usageCount }) =>
          name.toLocaleLowerCase('sr-Latn').includes(term) &&
          (!filterByUsage || usageCount > 0 === (usageFilter === 'in-use')),
      )
      .sort((a, b) => this.collator.compare(a.name, b.name) * sortDirection);
  });
  protected readonly pageCount = computed(() =>
    Math.max(1, Math.ceil(this.matching().length / this.pageSize())),
  );
  protected readonly pageStart = computed(() => (this.page() - 1) * this.pageSize());
  protected readonly visible = computed(() => {
    const offset = this.pageStart();
    return this.matching().slice(offset, offset + this.pageSize());
  });
  protected readonly pages = computed(() => {
    const start = Math.max(1, Math.min(this.page() - 2, this.pageCount() - 4));
    return Array.from({ length: Math.min(5, this.pageCount()) }, (_, index) => start + index);
  });

  protected name = '';
  protected selected: (CatalogItem & { catalog: Catalog }) | null = null;
  protected editorCatalog: Catalog = 'meal-types';
  protected deleting = false;
  protected ingredientSearch = '';
  protected ingredients: CatalogIngredient[] = [];
  protected ingredientIds = new Set<number>();
  protected ingredientsReady = false;

  protected readonly inbox = inject(Notifications);

  constructor() {
    inject(ActivatedRoute)
      .queryParamMap.pipe(takeUntilDestroyed())
      .subscribe((params) => {
        const reportId = Number(params.get('report'));
        if (Number.isSafeInteger(reportId) && reportId > 0 && this.session.user()?.role === 'ADMIN') {
          this.reports.requested.set(reportId);
          this.reports.items.reload();
          this.section.set('reports');
        }
        if (params.has('suggestion')) this.section.set('suggestions');
      });
  }

  async ngOnInit(): Promise<void> {
    await this.request(async () => {
      const results = await Promise.allSettled([this.loadCatalogs(), this.suggestionsState.load()]);
      if (results[0].status === 'rejected') throw results[0].reason;
    });
  }

  protected reload(): Promise<void> {
    return this.request(() => this.loadCatalogs());
  }

  private async loadCatalogs(): Promise<void> {
    await Promise.all([
      ...this.recipeTypes.map(({ catalog }) => this.load(catalog)),
      this.load('ingredient-categories'),
      this.load('allergens'),
    ]);
  }

  protected signOut(): void {
    this.session.end();
    void this.router.navigateByUrl('/login', { replaceUrl: true });
  }

  protected showCatalog(): void {
    if (this.section() === 'catalog') return;
    this.section.set('catalog');
    void this.request(() => this.load('ingredient-categories'));
  }

  protected selectCatalog(group: number): void {
    this.group.set(group);
    this.recipeFilter.set('all');
    this.usageFilter.set('all');
    this.search.set('');
    this.ascending.set(true);
    this.page.set(1);
  }
  protected searchFor(term: string): void {
    this.search.set(term);
    this.page.set(1);
  }

  protected sort(): void {
    this.ascending.update((value) => !value);
    this.page.set(1);
  }

  protected resizePage(size: number): void {
    this.pageSize.set(size);
    this.page.set(1);
  }

  protected open(
    dialog: HTMLDialogElement,
    entry: (CatalogItem & { catalog: Catalog }) | null,
    deleting = false,
  ): void {
    const recipeFilter = this.recipeFilter();
    this.selected = entry;
    this.editorCatalog =
      entry?.catalog ??
      (this.group() === 0 && recipeFilter !== 'all' ? recipeFilter : this.activeGroup().catalog);
    this.name = entry?.name ?? '';
    this.deleting = deleting;
    this.ingredientSearch = '';
    this.ingredients = [];
    this.ingredientIds = new Set();
    this.ingredientsReady = false;
    this.dialogError.set('');
    dialog.showModal();
    if (this.editorCatalog === 'allergens' && !deleting) {
      void this.loadIngredients(dialog);
    }
  }

  protected loadIngredients(dialog: HTMLDialogElement): Promise<void> {
    return this.request(async () => {
      this.ingredients = await firstValueFrom(this.api.ingredients(this.selected?.code));
      this.ingredientIds = new Set(
        this.ingredients.filter(({ linked }) => linked).map(({ id }) => id),
      );
      this.ingredientsReady = true;
    }, dialog);
  }

  protected matchingIngredients(): CatalogIngredient[] {
    const search = this.ingredientSearch.trim().toLocaleLowerCase();
    return this.ingredients.filter(({ name }) => name.toLocaleLowerCase().includes(search));
  }

  protected toggleIngredient(id: number, checked: boolean): void {
    if (checked) {
      this.ingredientIds.add(id);
    } else {
      this.ingredientIds.delete(id);
    }
  }

  protected async save(dialog: HTMLDialogElement): Promise<void> {
    const entry = this.selected;
    const catalog = this.editorCatalog;
    const originalCatalog = entry?.catalog ?? catalog;
    const moved = originalCatalog !== catalog;
    const name = this.name.trim();
    const deleting = this.deleting;
    if (!deleting && (!name || (catalog === 'allergens' && !this.ingredientsReady))) return;

    const ingredientsChanged =
      catalog === 'allergens' &&
      this.ingredients.some(({ id, linked }) => linked !== this.ingredientIds.has(id));
    if (entry && !deleting && !moved && name === entry.name && !ingredientsChanged) {
      dialog.close();
      return;
    }

    const ingredientIds = catalog === 'allergens' ? [...this.ingredientIds] : undefined;
    await this.request(async () => {
      if (deleting && entry) {
        await firstValueFrom(this.api.delete(catalog, entry.code));
      } else {
        await firstValueFrom(
          entry
            ? this.api.update(
                originalCatalog,
                entry.code,
                name,
                ingredientIds,
                moved ? catalog : undefined,
              )
            : this.api.create(catalog, name, ingredientIds),
        );
        if (!entry || moved) {
          this.search.set('');
          this.usageFilter.set('all');
          if (this.group() === 0 && this.recipeFilter() !== 'all') {
            this.recipeFilter.set(
              this.recipeTypes.find((type) => type.catalog === catalog)?.catalog ?? 'all',
            );
          }
        }
      }
      dialog.close();
    }, dialog);
    if (!dialog.open) {
      await this.request(async () => {
        if (moved) {
          await Promise.all([this.load(originalCatalog), this.load(catalog)]);
        } else {
          await this.load(catalog);
        }
        this.page.set(Math.min(this.page(), this.pageCount()));
      });
    }
  }

  private async load(catalog: Catalog): Promise<void> {
    const rows = await firstValueFrom(this.api.list(catalog));
    this.entries.update((entries) => ({ ...entries, [catalog]: rows }));
  }
  private async request(action: () => Promise<void>, dialog?: HTMLDialogElement): Promise<void> {
    if (this.busy()) return;
    this.busy.set(true);
    this.error.set('');
    this.dialogError.set('');

    try {
      await action();
    } catch (error) {
      const status = error instanceof HttpErrorResponse ? error.status : 0;
      const errorMessage = dialog ? this.dialogError : this.error;
      errorMessage.set(this.getRequestError(status, !!dialog));
    } finally {
      this.busy.set(false);
    }
  }

  private getRequestError(status: number, inDialog: boolean): string {
    if (status === 401 || status === 403) return 'Administrator access is required.';
    if (status === 404 && inDialog) {
      return 'This item is no longer available. Refresh the list and try again.';
    }
    if (status !== 409) return 'The request failed. Try again.';
    if (this.deleting) return 'This item is in use and cannot be deleted.';
    if (this.selected && this.selected.catalog !== this.editorCatalog) {
      return 'This type is in use or already exists in the selected group.';
    }
    return 'An item with this name already exists.';
  }
}
