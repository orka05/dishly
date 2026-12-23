import { HttpClient } from '@angular/common/http';
import { computed, effect, inject, Injectable, signal, untracked } from '@angular/core';
import { Client } from '@stomp/stompjs';
import { AuthSession } from '../../core/services/auth-session';

export interface Notice {
  id: number;
  type: string;
  message: string;
  link: string | null;
  createdAt: string;
  read: boolean;
}

const endpoint = '/api/notifications';

@Injectable({ providedIn: 'root' })
export class Notifications {
  private readonly http = inject(HttpClient);
  readonly session = inject(AuthSession);
  readonly items = signal<Notice[]>([]);
  readonly unread = computed(() => this.items().filter((item) => !item.read).length);
  readonly open = signal(false);
  readonly toast = signal<Notice | null>(null);
  readonly loading = signal(false);
  readonly error = signal('');
  readonly offline = signal(false);
  readonly pending = signal<number | null>(null);
  private version = 0;
  private toastTimer?: number;

  constructor() {
    effect((onCleanup) => {
      const token = this.session.accessToken();
      if (!token) return;
      const url = new URL('/ws/notifications', location.href);
      url.protocol = location.protocol === 'https:' ? 'wss:' : 'ws:';
      const client = new Client({
        brokerURL: url.href,
        connectHeaders: { Authorization: 'Bearer ' + token },
        reconnectDelay: 5000,
        connectionTimeout: 10000,
        onConnect: () => {
          if (!client.active) return;
          this.offline.set(false);
          client.subscribe('/user/queue/notifications', (frame) => {
            if (!client.active) return;
            const event = JSON.parse(frame.body) as {
              action: 'CREATED' | 'UPDATED';
              notification: Notice;
            };
            this.merge(event.notification);
            if (event.action === 'CREATED') {
              this.toast.set(event.notification);
              window.clearTimeout(this.toastTimer);
              this.toastTimer = window.setTimeout(() => this.toast.set(null), 5500);
            }
          });
          this.reload();
        },
        onWebSocketClose: () => {
          if (client.active) this.offline.set(true);
        },
      });
      untracked(() => this.reload());
      client.activate();
      onCleanup(() => {
        void client.deactivate({ force: true });
        ++this.version;
        window.clearTimeout(this.toastTimer);
        this.items.set([]);
        this.toast.set(null);
        this.open.set(false);
        this.pending.set(null);
        this.offline.set(false);
        this.error.set('');
        this.loading.set(false);
      });
    });
  }

  show() {
    this.open.set(true);
    this.toast.set(null);
    if (this.offline() || this.error()) this.reload();
  }

  reload() {
    const version = ++this.version;
    this.loading.set(true);
    this.error.set('');
    this.http.get<Notice[]>(endpoint).subscribe({
      next: (items) => {
        if (version !== this.version) return;
        this.items.set(items);
        this.loading.set(false);
      },
      error: () => {
        if (version !== this.version) return;
        this.error.set('Could not load notifications.');
        this.loading.set(false);
      },
    });
  }

  toggle(item: Notice) {
    if (this.pending() !== null) return;
    const token = this.session.accessToken();
    this.pending.set(item.id);
    this.error.set('');
    this.http.patch<Notice>(endpoint + '/' + item.id, { read: !item.read }).subscribe({
      next: (result) => {
        if (token !== this.session.accessToken()) return;
        this.pending.set(null);
        this.merge(result);
      },
      error: () => {
        if (token !== this.session.accessToken()) return;
        this.pending.set(null);
        this.error.set('Could not save the read status. Please try again.');
      },
    });
  }

  private merge(item: Notice) {
    this.items.update((items) =>
      [item, ...items.filter((row) => row.id !== item.id)].sort(
        (a, b) => Date.parse(b.createdAt) - Date.parse(a.createdAt) || b.id - a.id,
      ),
    );
    // A snapshot requested before this change may be stale.
    if (this.loading()) this.reload();
  }
}
