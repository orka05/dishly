import { DatePipe, TitleCasePipe } from '@angular/common';
import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import {
  Component,
  computed,
  effect,
  ElementRef,
  inject,
  Injectable,
  signal,
  viewChild,
} from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { Router, RouterLink } from '@angular/router';
import { Notifications } from '../../shared/notifications/notifications';
import { AuthSession } from '../../core/services/auth-session';
import { recipeImageUrl } from '../../shared/recipe-image-url';
import { ContentReport, labels } from '../reports/reports';

interface AdminReport extends Omit<ContentReport, 'reference'> {
  reporter: string;
  profile: string | null;
  image: string | null;
  rejectionReason: string | null;
  decidedAt: string | null;
  contentRemoved: boolean;
}

const endpoint = '/api/admin/reports';

@Injectable()
export class ReportQueue {
  private readonly http = inject(HttpClient);
  private readonly session = inject(AuthSession);
  private readonly inbox = inject(Notifications);
  private readonly latestReport = computed(
    () => this.inbox.items().find((item) => item.type === 'NEW_REPORT')?.id ?? 0,
  );
  readonly requested = signal<number | null>(null);
  readonly items = rxResource({
    params: () => (this.session.user()?.role === 'ADMIN' ? this.latestReport() : undefined),
    stream: () => this.http.get<AdminReport[]>(endpoint),
  });
  private readonly all = computed(() => (this.items.hasValue() ? this.items.value() : []));
  readonly active = computed(() => this.all().filter((item) => item.status === 'NEW'));
  readonly processed = computed(() => this.all().filter((item) => item.status !== 'NEW'));

  decide(id: number, accept: boolean, remove: boolean, reason: string) {
    return this.http.patch<void>(endpoint + '/' + id, {
      status: accept ? 'ACCEPTED' : 'REJECTED',
      remove: accept && remove,
      reason: accept && remove ? null : reason.trim(),
    });
  }
}

@Component({
  selector: 'app-admin-reports',
  imports: [DatePipe, TitleCasePipe, RouterLink],
  templateUrl: './admin-reports.html',
  styleUrls: ['./admin-reports.css', './decision-dialog.css'],
})
export class AdminReports {
  protected readonly queue = inject(ReportQueue);
  protected readonly labels = labels;
  protected readonly processed = signal(false);
  protected readonly selected = signal<number | null>(null);
  protected readonly rows = computed(() =>
    this.processed() ? this.queue.processed() : this.queue.active(),
  );
  protected readonly current = computed(
    () => this.rows().find((r) => r.id === this.selected()) ?? this.rows()[0],
  );
  protected readonly preview = computed(() => {
    const row = this.current();
    if (!row?.image) return null;
    return row.kind === 'AVATAR' ? row.image : recipeImageUrl(row.image);
  });

  private readonly dialog = viewChild.required<ElementRef<HTMLDialogElement>>('dialog');
  protected readonly reviewing = signal<AdminReport | null>(null);
  protected readonly accepting = signal(false);
  protected readonly remove = signal(false);
  protected readonly reason = signal('');
  protected readonly saving = signal(false);
  protected readonly needsMessage = computed(
    () => !this.accepting() || (!this.remove() && !!this.reviewing()?.image),
  );
  protected readonly canSubmit = computed(
    () => !this.saving() && (!this.needsMessage() || !!this.reason().trim()),
  );
  protected readonly message = signal('');
  protected readonly error = signal('');

  constructor() {
    const router = inject(Router);
    // Keep the report being read selected when a newer one arrives at the top.
    effect(() => {
      const current = this.current();
      if (current && this.selected() !== current.id && this.queue.requested() === null) {
        this.selected.set(current.id);
      }
    });
    effect(() => {
      const id = this.queue.requested();
      if (id === null || this.queue.items.isLoading() || !this.queue.items.hasValue()) return;
      const report = this.queue.items.value().find((item) => item.id === id);
      this.processed.set(!!report && report.status !== 'NEW');
      this.selected.set(report?.id ?? null);
      this.message.set(report ? '' : 'This report was withdrawn or is no longer available.');
      this.queue.requested.set(null);
      // Allow a second click on the same notification after switching workspace sections.
      void router.navigate(['/admin'], { replaceUrl: true });
    });
  }

  protected switchTab(processed: boolean): void {
    this.processed.set(processed);
    this.selected.set(null);
    this.message.set('');
    this.queue.items.reload();
  }

  protected open(item: AdminReport, accept: boolean): void {
    this.reviewing.set(item);
    this.accepting.set(accept);
    this.remove.set(!!item.image);
    this.reason.set('');
    this.error.set('');
    this.message.set('');
    this.dialog().nativeElement.showModal();
  }

  protected submit(): void {
    const item = this.reviewing();
    if (!item || !this.canSubmit()) return;
    this.saving.set(true);
    this.error.set('');
    this.queue.decide(item.id, this.accepting(), this.remove(), this.reason()).subscribe({
      next: () => {
        this.message.set(
          this.accepting()
            ? item.image
              ? 'Report accepted. The reporter and content owner were notified.'
              : 'Report accepted. Reporter notified.'
            : 'Report rejected. Reporter notified.',
        );
        this.finish();
      },
      error: (err: HttpErrorResponse) => {
        if (err.status === 409) {
          this.message.set('The report or content has changed. Review the updated list.');
          this.finish();
        } else {
          this.saving.set(false);
          this.error.set('Could not save the decision. Please try again.');
        }
      },
    });
  }

  private finish(): void {
    this.saving.set(false);
    this.dialog().nativeElement.close();
    this.selected.set(null);
    this.queue.items.reload();
  }
}
