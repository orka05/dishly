import { Component, computed, inject, model, signal } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { MapArea } from '../../core/models/recipe.models';
import { RecipeApi } from '../../core/recipe-api';

export function areaLabel(area: MapArea): string {
  return [area.region, area.country].filter(Boolean).join(', ');
}

function searchable(text: string): string {
  return text.trim().toLowerCase().normalize('NFD').replace(/\p{M}/gu, '');
}

@Component({
  selector: 'app-area-search',
  templateUrl: './area-search.html',
  styleUrl: './area-search.css',
})
export class AreaSearch {
  private readonly api = inject(RecipeApi);
  readonly area = model<MapArea | null>(null);
  protected readonly areas = rxResource({ stream: () => this.api.getMapAreas() });
  protected readonly label = areaLabel;
  protected readonly query = signal('');
  protected readonly open = signal(false);
  protected readonly active = signal(-1);
  private readonly options = computed(() =>
    this.areas.hasValue()
      ? this.areas.value().map((area) => ({ area, key: searchable(areaLabel(area)) }))
      : [],
  );
  protected readonly matches = computed(() => {
    const query = searchable(this.query());
    const starts = this.options().filter(({ key }) => key.startsWith(query));
    const others = this.options().filter(({ key }) => key.indexOf(query) > 0);
    return [...starts, ...others].slice(0, 6).map(({ area }) => area);
  });

  protected edit(value: string) {
    this.query.set(value);
    this.active.set(-1);
    this.open.set(true);
    if (!value.trim()) this.area.set(null);
  }

  protected select(area: MapArea | null) {
    this.area.set(area);
    this.query.set(area ? areaLabel(area) : '');
    this.open.set(false);
    this.active.set(-1);
  }

  protected dismiss() {
    this.select(this.area());
  }

  protected onKey(event: KeyboardEvent) {
    const matches = this.matches();
    if (event.key === 'Escape') {
      this.dismiss();
    } else if (event.key === 'Enter' && this.open()) {
      if (this.areas.error()) this.areas.reload();
      else if (matches.length) this.select(matches[Math.max(this.active(), 0)]);
    } else if (['ArrowDown', 'ArrowUp'].includes(event.key) && matches.length) {
      event.preventDefault();
      this.open.set(true);
      const next = this.active() + (event.key === 'ArrowDown' ? 1 : -1);
      this.active.set(next < 0 ? matches.length - 1 : next % matches.length);
      document.getElementById('area-' + this.active())?.scrollIntoView({ block: 'nearest' });
    }
  }
}
