import { DatePipe, formatDate } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, ElementRef, inject, signal, viewChild } from '@angular/core';
import { rxResource, toSignal } from '@angular/core/rxjs-interop';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { firstValueFrom, Observable } from 'rxjs';

import { ShoppingItem, ShoppingList } from '../../core/models/shopping-list.models';
import { AuthSession } from '../../core/services/auth-session';
import { ShoppingListApi } from '../../core/services/shopping-list-api';
import { SiteNavigation } from '../../layout/site-navigation/site-navigation';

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
  private readonly params = toSignal(inject(ActivatedRoute).queryParamMap);
  private readonly dialog = viewChild.required<ElementRef<HTMLDialogElement>>('editor');

  protected readonly lists = rxResource({
    params: () => this.session.user()?.id,
    stream: () => this.api.active(),
  });
  protected readonly options = rxResource({ stream: () => this.api.options() });
  protected readonly selected = computed<ShoppingList | undefined>(() => {
    const lists = this.lists.hasValue() ? this.lists.value() : [];
    const id = Number(this.params()?.get('list'));
    return lists.find((list) => list.id === id) ?? lists[0];
  });
  protected readonly busy = signal(false);
  protected readonly error = signal('');
  protected readonly status = signal('');
  protected readonly mode = signal<'list' | 'item' | 'remove' | 'all' | null>(null);
  protected editingList: ShoppingList | null = null;
  protected editingItem: ShoppingItem | null = null;
  protected listDraft = { name: '', date: '', time: '', permanent: false };
  protected itemDraft = { ingredientId: 0, quantity: 1, unitCode: '' };

  protected purchased(list: ShoppingList) {
    return list.items.filter((item) => item.purchased).length;
  }

  protected select(id: number | null) {
    this.error.set('');
    void this.router.navigate([], { queryParams: { list: id }, replaceUrl: true });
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

  protected open(mode: 'list' | 'item' | 'remove' | 'all', item: ShoppingItem | null = null) {
    this.editingItem = item;
    this.error.set('');
    this.status.set('');
    this.mode.set(mode);
    this.dialog().nativeElement.showModal();
  }

  protected close() {
    this.dialog().nativeElement.close();
    this.mode.set(null);
    this.error.set('');
  }

  protected submit() {
    const list = this.selected();
    const item = this.editingItem;
    if (this.mode() === 'list') {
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
      void this.change(
        this.editingList ? this.api.update(this.editingList.id, input) : this.api.create(input),
      );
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
    const owner = this.session.user()?.id;
    try {
      const updated = await firstValueFrom(request);
      if (owner !== this.session.user()?.id) return;
      this.close();
      this.lists.update((current) => {
        const lists = current ?? [];
        if (updated.archivedAt) return lists.filter((list) => list.id !== updated.id);
        if (!lists.some((list) => list.id === updated.id)) return [updated, ...lists];
        return lists.map((list) => (list.id === updated.id ? updated : list));
      });
      if (updated.archivedAt) {
        this.status.set(updated.name + ' completed and archived.');
        this.select(null);
      } else {
        this.select(updated.id);
      }
    } catch (error) {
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
      this.busy.set(false);
    }
  }
}
