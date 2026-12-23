import { Component, effect, inject, signal, viewChild, ElementRef } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { recipeImageUrl } from '../../shared/recipe-image-url';
import { labels, Reports, ReportSelection } from './reports';

@Component({
  selector: 'app-report-content',
  imports: [RouterLink],
  templateUrl: './report-content.html',
  styleUrls: ['./reports.css', './report-dialog.css'],
})
export class ReportContent {
  protected readonly details = signal('');
  private readonly reports = inject(Reports);
  private readonly dialog = viewChild.required<ElementRef<HTMLDialogElement>>('dialog');
  protected readonly selected = signal<ReportSelection | null>(null);
  protected readonly reason = signal('');
  protected readonly sending = signal(false);
  protected readonly error = signal('');
  protected readonly sent = signal(false);
  protected readonly labels = labels;
  protected readonly image = recipeImageUrl;

  constructor() {
    this.reports.open.pipe(takeUntilDestroyed()).subscribe((item) => this.open(item));
    effect((onCleanup) => {
      if (!this.sent()) return;
      const timer = window.setTimeout(() => this.sent.set(false), 5500);
      onCleanup(() => window.clearTimeout(timer));
    });
  }

  private open(target: ReportSelection): void {
    this.details.set('');
    this.selected.set(target);
    this.reason.set('');
    this.error.set('');
    this.sent.set(false);
    this.dialog().nativeElement.showModal();
  }

  protected submit(): void {
    const target = this.selected();
    const reason = this.reason().trim();
    if (!target || !reason || this.sending()) return;
    this.sending.set(true);
    const description = [reason, this.details().trim()].filter(Boolean).join('\n');
    this.reports.create(target, description).subscribe({
      next: () => {
        this.sending.set(false);
        this.sent.set(true);
        this.dialog().nativeElement.close();
      },
      error: () => {
        this.sending.set(false);
        this.error.set('Could not submit this report. Please try again.');
      },
    });
  }
}
