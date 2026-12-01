import { computed, inject, Injectable, signal } from '@angular/core';
import { firstValueFrom } from 'rxjs';

import { AdminCatalogApi } from './admin-catalog-api';
import { CategorySuggestion } from './admin-catalog.models';

@Injectable()
export class CategorySuggestionsState {
  private readonly api = inject(AdminCatalogApi);
  private readonly rows = signal<CategorySuggestion[] | null>(null);

  readonly suggestions = computed(() => this.rows() ?? []);
  readonly pendingCount = computed(
    () => this.rows()?.filter(({ status }) => status === 'PENDING').length,
  );

  async load(): Promise<void> {
    this.rows.set(await firstValueFrom(this.api.listSuggestions()));
  }

  async review(id: string, decision: 'approve' | 'reject', name: string): Promise<void> {
    await firstValueFrom(this.api.reviewSuggestion(id, decision, name));
    const approved = decision === 'approve';
    this.rows.update((rows) =>
      rows?.map((row) => {
        if (row.id !== id) return row;
        return {
          ...row,
          status: approved ? 'ACCEPTED' : 'REJECTED',
          approvedName: approved ? name : null,
        };
      }) ?? null,
    );
  }
}
