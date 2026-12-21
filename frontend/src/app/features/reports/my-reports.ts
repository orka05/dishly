import { DatePipe, TitleCasePipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { rxResource, toSignal } from '@angular/core/rxjs-interop';
import { ActivatedRoute } from '@angular/router';
import { map } from 'rxjs';
import { labels, Reports } from './reports';

@Component({
  selector: 'app-my-reports',
  imports: [DatePipe, TitleCasePipe],
  styleUrl: './reports.css',
  template: `
    <p>Only you can see your reports.</p>
    @if (error()) {
      <p role="alert">{{ error() }}</p>
    }
    @if (items.error()) {
      <button (click)="items.reload()">Could not load reports. Retry</button>
    } @else if (items.isLoading()) {
      <p>Loading reports…</p>
    } @else {
      @for (item of items.value(); track item.id) {
        <article [class.highlight]="item.id === selected()">
          <div class="options">
            <strong>{{ labels[item.kind] }} · {{ item.targetTitle }}</strong>
            <span>{{ item.status | titlecase }}</span>
          </div>
          <small>{{ item.createdAt | date: 'medium' }}</small>
          <p>{{ item.reason }}</p>
          @if (item.status === 'NEW') {
            <button (click)="withdraw(item.id)" [disabled]="pending() !== null">
              Withdraw report
            </button>
          }
        </article>
      } @empty {
        <p>You haven't submitted any reports yet.</p>
      }
    }
  `,
})
export class MyReports {
  private readonly reports = inject(Reports);
  protected readonly labels = labels;
  protected readonly selected = toSignal(
    inject(ActivatedRoute).queryParamMap.pipe(map(params => Number(params.get('report')))),
    { initialValue: 0 },
  );
  protected readonly items = rxResource({
    params: () => this.selected(),
    stream: ({ params }) => this.reports.list().pipe(
      map(items => items.sort((a, b) => Number(b.id === params) - Number(a.id === params))),
    ),
  });
  protected readonly pending = signal<number | null>(null);
  protected readonly error = signal('');

  protected withdraw(id: number): void {
    this.pending.set(id);
    this.error.set('');
    this.reports.withdraw(id).subscribe({
      next: (updated) => {
        this.items.update((items) => items?.map((item) => (item.id === id ? updated : item)));
        this.pending.set(null);
      },
      error: () => {
        this.pending.set(null);
        this.error.set('Could not withdraw this report. Check its current status.');
        this.items.reload();
      },
    });
  }
}
