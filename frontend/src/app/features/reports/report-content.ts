import { Component, inject, input, signal, viewChild, ElementRef } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import type { RecipeCard } from '../../core/models/recipe.models';
import { recipeImageUrl } from '../../shared/recipe-image-url';
import { labels, Reports, Target } from './reports';

@Component({
  selector: 'app-report-content',
  imports: [RouterLink],
  templateUrl: './report-content.html',
  styleUrls: ['./reports.css', './report-dialog.css'],
})
export class ReportContent {
  readonly recipe = input.required<RecipeCard>();
  protected readonly details = signal('');
  private readonly reports = inject(Reports);
  private readonly dialog = viewChild.required<ElementRef<HTMLDialogElement>>('dialog');
  protected readonly targets = rxResource({
    params: () => this.recipe().id,
    stream: ({ params }) => this.reports.targets(params),
  });
  protected readonly showPhotos = signal(false);
  protected readonly selected = signal<Target | null>(null);
  protected readonly reason = signal('');
  protected readonly sending = signal(false);
  protected readonly error = signal('');
  protected readonly sent = signal(false);
  protected readonly labels = labels;
  protected readonly image = recipeImageUrl;

  openRecipe(): void {
    const { id } = this.recipe();
    this.open({ kind: 'RECIPE', reference: String(id) });
  }

  protected open(target: Target): void {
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
    this.reports.create(this.recipe().id, target, description).subscribe({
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
