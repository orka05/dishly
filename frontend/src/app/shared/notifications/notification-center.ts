import { DatePipe, TitleCasePipe } from '@angular/common';
import { Component, effect, ElementRef, inject, viewChild } from '@angular/core';
import { Router } from '@angular/router';
import { Notifications } from './notifications';

@Component({
  selector: 'app-notification-center',
  imports: [DatePipe, TitleCasePipe],
  templateUrl: './notification-center.html',
  styleUrl: './notification-center.css',
})
export class NotificationCenter {
  protected readonly inbox = inject(Notifications);
  private readonly router = inject(Router);
  private readonly dialog = viewChild.required<ElementRef<HTMLDialogElement>>('dialog');

  constructor() {
    effect(() => {
      const dialog = this.dialog().nativeElement;
      if (this.inbox.open()) dialog.showModal();
      else dialog.close();
    });
  }

  protected navigate(link: string) {
    this.inbox.toast.set(null);
    this.inbox.open.set(false);
    void this.router.navigateByUrl(link);
  }
}

@Component({
  selector: 'app-notification-bell',
  template: `@if (inbox.session.isLoggedIn()) {
    <button
      type="button"
      aria-haspopup="dialog"
      [attr.aria-label]="'Notifications, ' + inbox.unread() + ' unread'"
      (click)="inbox.show()"
    >
      <img src="dishly/admin/header-bell.svg" width="22" height="22" alt="" />
      @if (inbox.unread()) {
        <span>{{ inbox.unread() }}</span>
      }
    </button>
  }`,
  styles: `
    button {
      display: grid;
      place-items: center;
      position: relative;
      width: 40px;
      height: 40px;
      border: 0;
      border-radius: 50%;
      background: transparent;
      cursor: pointer;
    }
    button:hover {
      background: #ffebcf;
    }
    span {
      position: absolute;
      right: -3px;
      top: -2px;
      border-radius: 20px;
      min-width: 19px;
      padding: 2px 5px;
      background: #b94408;
      color: white;
      font:
        800 11px Nunito,
        sans-serif;
    }
  `,
})
export class NotificationBell {
  protected readonly inbox = inject(Notifications);
}
