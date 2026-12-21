import { Component, ElementRef, inject, input, signal } from '@angular/core';
import { AuthSession } from '../../core/services/auth-session';
import { Reports, Photo } from './reports';

@Component({
  selector: 'app-photo-menu',
  styleUrl: './photo-menu.css',
  template: `
    @let item = photo();
    @let user = session.user();
    @if (user && user.role === 'USER' && item.reference !== '/dishly/home/removed.svg' &&
      (item.kind === 'AVATAR' || item.authorId !== user.id)) {
      <button
        #trigger
        class="trigger"
        type="button"
        aria-label="Photo options"
        [attr.aria-expanded]="expanded()"
        (click)="trigger.focus(); expanded.set(!expanded())"
      >
        •••
      </button>
      @if (expanded()) {
        <button type="button" class="report" (mousedown)="$event.preventDefault()" (click)="report()">Report</button>
      }
    }
  `,
  host: {
    '(keydown.escape)': 'close()',
    '(focusout)': 'onBlur($event)',
  },
})
export class PhotoMenu {
  readonly photo = input.required<Photo>();
  protected readonly session = inject(AuthSession);
  protected readonly expanded = signal(false);
  private readonly reports = inject(Reports);
  private readonly host = inject(ElementRef<HTMLElement>);

  protected onBlur(event: FocusEvent): void {
    if (!this.host.nativeElement.contains(event.relatedTarget as Node | null)) {
      this.expanded.set(false);
    }
  }

  protected close(): void {
    this.host.nativeElement.querySelector('button')?.focus();
    this.expanded.set(false);
  }

  protected report(): void {
    this.close();
    this.reports.open.next(this.photo());
  }
}
