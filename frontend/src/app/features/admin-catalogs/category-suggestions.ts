import { DatePipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { ActivatedRoute, Router } from '@angular/router';
import { FormsModule } from '@angular/forms';
import { CategorySuggestion, SuggestionStatus } from './admin-catalog.models';
import { CategorySuggestionsState } from './category-suggestions-state';

const statuses = [
  { value: 'PENDING', label: 'Pending' },
  { value: 'ACCEPTED', label: 'Accepted' },
  { value: 'REJECTED', label: 'Rejected' },
] as const;

@Component({
  selector: 'app-category-suggestions',
  imports: [DatePipe, FormsModule],
  templateUrl: './category-suggestions.html',
  styleUrl: './category-suggestions.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class CategorySuggestions {
  private readonly state = inject(CategorySuggestionsState);
  private readonly suggestions = this.state.suggestions;

  protected readonly statuses = statuses;
  protected readonly status = signal<SuggestionStatus>('PENDING');
  protected readonly title = computed(
    () => statuses.find(({ value }) => value === this.status())?.label,
  );
  protected readonly pendingCount = this.state.pendingCount;
  protected readonly search = signal('');
  protected readonly newest = signal(true);
  protected readonly page = signal(1);
  private readonly pageSize = 8;
  protected readonly results = computed(() => {
    const query = this.search().trim().toLocaleLowerCase();
    const rows = this.suggestions().filter(
      ({ status, name, ingredient, author, approvedName }) =>
        status === this.status() &&
        [name, ingredient, author, approvedName].some((value) =>
          value?.toLocaleLowerCase().includes(query),
        ),
    );
    return this.newest() ? rows : rows.reverse();
  });
  protected readonly pageCount = computed(() =>
    Math.max(1, Math.ceil(this.results().length / this.pageSize)),
  );
  protected readonly offset = computed(() => (this.page() - 1) * this.pageSize);
  protected readonly visible = computed(() =>
    this.results().slice(this.offset(), this.offset() + this.pageSize),
  );
  private readonly selectedId = signal<string | null>(null);
  protected readonly selected = computed(() =>
    this.suggestions().find(({ id }) => id === this.selectedId()),
  );
  protected readonly loading = signal(false);
  protected readonly saving = signal(false);
  protected readonly loadError = signal('');
  protected readonly reviewError = signal('');
  protected readonly feedback = signal('');
  protected name = '';

  private readonly router = inject(Router);

  constructor() {
    let initial = true;
    inject(ActivatedRoute)
      .queryParamMap.pipe(takeUntilDestroyed())
      .subscribe((params) => {
        const id = params.get('suggestion');
        if (initial || id) void this.load(id);
        initial = false;
      });
  }

  protected async load(targetId: string | null = null): Promise<void> {
    this.loading.set(true);
    this.loadError.set('');
    try {
      await this.state.load();
      if (targetId) {
        const target = this.suggestions().find((item) => item.id === targetId);
        void this.router.navigate(['/admin'], { replaceUrl: true });
        if (!target) {
          this.loadError.set('This suggestion is no longer available.');
          return;
        }
        this.search.set('');
        this.status.set(target.status);
        this.page.set(1 + Math.floor(this.results().indexOf(target) / this.pageSize));
        this.open(target);
        return;
      }
      this.page.set(Math.min(this.page(), this.pageCount()));
      this.open(this.visible().find(({ id }) => id === this.selectedId()) ?? this.visible()[0]);
    } catch (error) {
      const code = error instanceof HttpErrorResponse ? error.status : 0;
      this.loadError.set(
        code === 401 || code === 403
          ? 'Administrator access is required.'
          : 'Could not load suggestions. Try again.',
      );
    } finally {
      this.loading.set(false);
    }
  }

  protected filter(status: SuggestionStatus): void {
    this.status.set(status);
    this.showPage(1);
  }

  protected searchFor(query: string): void {
    this.search.set(query);
    this.showPage(1);
  }

  protected sort(): void {
    this.newest.update((value) => !value);
    this.showPage(1);
  }

  protected showPage(page: number): void {
    this.page.set(page);
    this.open(this.visible()[0]);
  }

  protected open(suggestion?: CategorySuggestion): void {
    this.selectedId.set(suggestion?.id ?? null);
    this.name = suggestion?.name ?? '';
    this.reviewError.set('');
  }

  protected async review(decision: 'approve' | 'reject'): Promise<void> {
    const suggestion = this.selected();
    const name = this.name.trim();
    if (
      !suggestion ||
      suggestion.status !== 'PENDING' ||
      this.saving() ||
      (decision === 'approve' && !name)
    )
      return;

    this.saving.set(true);
    this.reviewError.set('');
    this.feedback.set('');
    try {
      await this.state.review(suggestion.id, decision, name);
      this.feedback.set(
        decision === 'approve' ? 'Suggestion accepted and category added.' : 'Suggestion rejected.',
      );
      this.showPage(Math.min(this.page(), this.pageCount()));
    } catch (error) {
      const code = error instanceof HttpErrorResponse ? error.status : 0;
      this.reviewError.set(
        code === 409
          ? 'This suggestion has already been reviewed or the category name is in use.'
          : code === 404
            ? 'This suggestion is no longer available.'
            : code === 401 || code === 403
              ? 'Administrator access is required.'
              : 'Could not save the decision. Try again.',
      );
    } finally {
      this.saving.set(false);
    }
  }
}
