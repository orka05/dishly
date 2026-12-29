import { DatePipe, formatDate } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import {
  Component,
  computed,
  DestroyRef,
  effect,
  ElementRef,
  inject,
  signal,
  untracked,
  viewChild,
} from '@angular/core';
import { rxResource, takeUntilDestroyed, toSignal } from '@angular/core/rxjs-interop';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { firstValueFrom, Observable, Subject, takeUntil } from 'rxjs';

import { ShoppingItem, ShoppingList } from '../../core/models/shopping-list.models';
import { AuthSession } from '../../core/services/auth-session';
import { ShoppingListApi } from '../../core/services/shopping-list-api';
import { SiteNavigation } from '../../layout/site-navigation/site-navigation';

type DialogMode = 'list' | 'item' | 'remove' | 'all' | 'archive' | 'reactivate' | 'copy';

@Component({
  selector: 'app-shopping-lists',
  imports: [DatePipe, FormsModule, SiteNavigation],
  templateUrl: './shopping-lists.html',
  styleUrls: ['../recipe-form/recipe-form-fields.css', './shopping-lists.css'],
})
export class ShoppingLists {
  private readonly api = inject(ShoppingListApi);
  private readonly session = inject(AuthSession);
  private readonly router = inject(Router);
  private readonly destroyRef = inject(DestroyRef);
  private readonly sessionChanged = new Subject<void>();
  private readonly params = toSignal(inject(ActivatedRoute).queryParamMap);
  protected readonly requestedId = computed(() => this.params()?.get('list') ?? null);
  private readonly ownerId = computed(() => {
    const user = this.session.user();
    return user?.role === 'USER' ? user.id : undefined;
  });
  private readonly dialog = viewChild.required<ElementRef<HTMLDialogElement>>('editor');

  protected readonly inArchive = computed(() => this.params()?.get('view') === 'archive');
  protected readonly lists = rxResource({
    params: () => {
      const userId = this.ownerId();
      return userId ? { userId, archived: this.inArchive() } : undefined;
    },
    stream: ({ params }) => (params.archived ? this.api.archived() : this.api.active()),
  });
  protected readonly options = rxResource({
    params: this.ownerId,
    stream: () => this.api.options(),
  });
  protected readonly selected = computed<ShoppingList | undefined>(() => {
    const lists = this.lists.hasValue() ? this.lists.value() : [];
    const id = this.requestedId();
    return id === null ? lists[0] : lists.find((list) => String(list.id) === id);
  });
  protected readonly busy = signal(false);
  protected readonly error = signal('');
  protected readonly status = signal('');
  protected readonly mode = signal<DialogMode | null>(null);
  protected editingList: ShoppingList | null = null;
  protected editingItem: ShoppingItem | null = null;
  protected listDraft = { name: '', date: '', time: '', permanent: false };
  protected itemDraft = { ingredientId: 0, quantity: 1, unitCode: '' };

  constructor() {
    let previous = this.session.user();
    effect(() => {
      const user = this.session.user();
      if (previous === user) return;
      previous = user;
      untracked(() => {
        this.sessionChanged.next();
        this.close();
        this.busy.set(false);
        this.status.set('');
        const path =
          user?.role === 'USER' ? '/groceries' : user?.role === 'ADMIN' ? '/admin' : '/login';
        void this.router.navigateByUrl(path, { replaceUrl: true });
      });
    });

    // Older reminders still point to the active view after a trip is archived.
    effect(() => {
      const id = this.requestedId();
      if (
        id !== null &&
        !this.inArchive() &&
        !this.busy() &&
        this.lists.hasValue() &&
        !this.selected()
      ) {
        void this.select(id, true);
      }
    });
  }

  protected purchased(list: ShoppingList) {
    return list.items.filter((item) => item.purchased).length;
  }

  protected select(id: number | string | null, archived = this.inArchive()) {
    this.error.set('');
    return this.router.navigate([], {
      queryParams: { view: archived ? 'archive' : null, list: id },
      replaceUrl: true,
    });
  }

  protected switchView(archived: boolean) {
    this.status.set('');
    this.select(null, archived);
  }

  protected copyList(list: ShoppingList) {
    this.editingList = null;
    this.listDraft = {
      name: ('Copy of ' + list.name).slice(0, 120),
      date: '',
      time: '',
      permanent: list.permanent,
    };
    this.open('copy');
  }

  protected editList(list: ShoppingList | null = null) {
    this.editingList = list;
    this.listDraft = {
      name: list?.name ?? '',
      date: list?.plannedDate ?? '',
      time: list?.reminderAt ? formatDate(list.reminderAt, 'HH:mm', 'en-US') : '',
      permanent: list?.permanent ?? false,
    };
    this.open('list');
  }

  protected editItem(item: ShoppingItem | null = null) {
    this.itemDraft = {
      ingredientId: item?.ingredientId ?? 0,
      quantity: item?.quantity ?? 1,
      unitCode: item?.unitCode ?? '',
    };
    this.open('item', item);
  }

  protected open(mode: DialogMode, item: ShoppingItem | null = null) {
    this.editingItem = item;
    this.error.set('');
    this.status.set('');
    this.mode.set(mode);
    this.dialog().nativeElement.showModal();
  }

  protected close() {
    this.dialog().nativeElement.close();
    this.mode.set(null);
    this.editingList = null;
    this.editingItem = null;
    this.listDraft = { name: '', date: '', time: '', permanent: false };
    this.itemDraft = { ingredientId: 0, quantity: 1, unitCode: '' };
    this.error.set('');
  }

  protected submit() {
    const list = this.selected();
    const item = this.editingItem;
    if (this.mode() === 'list' || this.mode() === 'copy') {
      const { name, date, time, permanent } = this.listDraft;
      const reminder = date && time ? new Date(date + 'T' + time) : null;
      if (
        reminder &&
        !(reminder.getTime() > Date.now()) &&
        reminder.getTime() !== Date.parse(this.editingList?.reminderAt ?? '')
      ) {
        this.error.set('Choose a future time for the reminder.');
        return;
      }
      const input = {
        name: name.trim(),
        plannedDate: date || null,
        reminderAt: reminder?.toISOString() ?? null,
        permanent,
      };
      if (this.mode() === 'copy') {
        if (list) void this.change(this.api.copy(list.id, input));
        return;
      }
      void this.change(
        this.editingList ? this.api.update(this.editingList.id, input) : this.api.create(input),
      );
    } else if (list && this.mode() === 'archive') {
      void this.change(this.api.archive(list.id));
    } else if (list && this.mode() === 'reactivate') {
      void this.change(this.api.reactivate(list.id));
    } else if (list && this.mode() === 'item') {
      void this.change(
        item
          ? this.api.updateItem(list.id, item.id, this.itemDraft)
          : this.api.addItem(list.id, this.itemDraft),
      );
    } else if (list && this.mode() === 'remove' && item) {
      void this.change(this.api.removeItem(list.id, item.id));
    } else if (list && this.mode() === 'all') {
      void this.change(this.api.purchaseAll(list.id));
    }
  }

  protected toggle(list: ShoppingList, item: ShoppingItem, event: Event) {
    // Keep the checkbox in sync with the saved state, even if the request fails.
    event.preventDefault();
    void this.change(this.api.setPurchased(list.id, item.id, !item.purchased));
  }

  private async change(request: Observable<ShoppingList>) {
    if (this.busy()) return;
    this.busy.set(true);
    this.error.set('');
    this.status.set('');
    const owner = this.session.user();
    const action = this.mode();
    try {
      const updated = await firstValueFrom(
        request.pipe(takeUntil(this.sessionChanged), takeUntilDestroyed(this.destroyRef)),
        { defaultValue: null },
      );
      if (!updated || owner !== this.session.user()) return;
      this.close();
      if (this.inArchive()) {
        this.status.set(updated.name + (action === 'reactivate' ? ' reactivated.' : ' created.'));
        await this.select(updated.id, false);
        return;
      }
      this.lists.update((current) => {
        const lists = current ?? [];
        if (updated.archivedAt) return lists.filter((list) => list.id !== updated.id);
        if (!lists.some((list) => list.id === updated.id)) return [updated, ...lists];
        return lists.map((list) => (list.id === updated.id ? updated : list));
      });
      if (updated.archivedAt) {
        this.status.set(
          updated.name + (action === 'archive' ? ' archived.' : ' completed and archived.'),
        );
        await this.select(null);
      } else {
        await this.select(updated.id);
      }
    } catch (error) {
      if (owner !== this.session.user()) return;
      if (error instanceof HttpErrorResponse && error.status === 404) {
        this.close();
        this.lists.reload();
        this.error.set('This list or item is no longer available.');
      } else if (error instanceof HttpErrorResponse && error.status === 409) {
        this.error.set(
          'Check the total quantity and whether the ingredient already uses this unit.',
        );
      } else {
        this.error.set('Could not save changes. Check the details and try again.');
      }
    } finally {
      if (owner === this.session.user()) this.busy.set(false);
    }
  }
}
