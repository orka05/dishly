import { computed, effect, inject, Injectable, signal } from '@angular/core';
import { firstValueFrom } from 'rxjs';

import { Notifications } from '../../shared/notifications/notifications';
import { AdminCatalogApi } from './admin-catalog-api';
import { CategorySuggestion } from './admin-catalog.models';

@Injectable()
export class CategorySuggestionsState {
  private readonly api = inject(AdminCatalogApi);
  private readonly rows = signal<CategorySuggestion[] | null>(null);
  private readonly inbox = inject(Notifications);
  private readonly latestSuggestion = computed(
    () => this.inbox.items().find((item) => item.type === 'CATEGORY_SUGGESTION')?.id,
  );
  private loading?: Promise<void>;

  readonly suggestions = computed(() => this.rows() ?? []);
  readonly pendingCount = computed(
    () => this.rows()?.filter(({ status }) => status === 'PENDING').length,
  );

  constructor() {
    let lastSeen = this.latestSuggestion();
    effect(() => {
      const current = this.latestSuggestion();
      if (current === lastSeen) return;
      lastSeen = current;
      if (current !== undefined) {
        // Refresh in the background without resetting the active review or its filters.
        void this.refresh();
      }
    });
  }

  load(): Promise<void> {
    return (this.loading ??= firstValueFrom(this.api.listSuggestions())
      .then((rows) => this.rows.set(rows))
      .finally(() => (this.loading = undefined)));
  }

  private async refresh(): Promise<void> {
    // A request already in flight may predate the notification.
    await this.loading?.catch(() => undefined);
    await this.load().catch(() => undefined);
  }

  async review(id: string, decision: 'approve' | 'reject', name: string): Promise<void> {
    await firstValueFrom(this.api.reviewSuggestion(id, decision, name));
    const approved = decision === 'approve';
    this.rows.update(
      (rows) =>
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
