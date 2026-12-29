import { DecimalPipe } from '@angular/common';
import {
  afterRenderEffect,
  Component,
  ElementRef,
  inject,
  OnDestroy,
  signal,
  viewChild,
} from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import * as L from 'leaflet';
import { MapArea, MapSource, RecipeMarker } from '../../core/models/recipe.models';
import { RecipeApi } from '../../core/recipe-api';
import { SiteNavigation } from '../../layout/site-navigation/site-navigation';
import { recipeImageUrl } from '../../shared/recipe-image-url';
import { AreaSearch, areaLabel } from './area-search';
import { MapGroup, mapGroups, recipeBounds } from './map-groups';

@Component({
  selector: 'app-recipe-map',
  imports: [SiteNavigation, AreaSearch, RouterLink, DecimalPipe],
  templateUrl: './recipe-map.html',
  styleUrl: './recipe-map.css',
})
export class RecipeMap implements OnDestroy {
  private readonly api = inject(RecipeApi);
  private readonly container = viewChild.required<ElementRef<HTMLElement>>('map');
  private readonly markers = L.featureGroup();
  private readonly tiles = L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png', {
    maxZoom: 19,
    attribution:
      '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors',
  });
  private map?: L.Map;
  private selectedMarker?: L.Marker;
  private readonly panel = viewChild<ElementRef<HTMLElement>>('panel');

  protected readonly source = signal<MapSource>('AUTHOR');
  protected readonly area = signal<MapArea | null>(null);
  protected readonly areaLabel = areaLabel;
  protected readonly selected = signal<RecipeMarker[]>([]);
  protected readonly image = recipeImageUrl;
  protected readonly tileError = signal(false);
  protected readonly recipes = rxResource({
    params: () => ({ source: this.source(), area: this.area() }),
    stream: ({ params }) => this.api.getMarkers(params.source, params.area),
  });

  constructor() {
    afterRenderEffect(() => {
      const panel = this.panel()?.nativeElement;
      if (this.selected().length && panel && this.selectedMarker && this.map) {
        panel.scrollTop = 0;
        panel.focus({ preventScroll: true });
        // Keep the pin visible beside the desktop panel or above the mobile sheet.
        const isSheet = window.matchMedia('(max-width: 800px)').matches;
        this.map.panInside(this.selectedMarker.getLatLng(), {
          paddingTopLeft: [24, 44],
          paddingBottomRight: isSheet
            ? [24, panel.offsetHeight + 30]
            : [panel.offsetWidth + 40, 20],
          animate: false,
        });
      }
    });
    afterRenderEffect(() => {
      this.map ??= this.createMap();
      const area = this.area();
      const recipes = this.recipes.hasValue() ? this.recipes.value() : [];
      if (area) {
        this.map.fitBounds(
          [
            [area.south, area.west],
            [area.north, area.east],
          ],
          {
            padding: [42, 42],
            maxZoom: area.region ? 11 : 7,
            animate: false,
          },
        );
      } else if (recipes.length) {
        this.showAll();
      } else if (!this.recipes.isLoading()) {
        this.map.setView([25, 10], 2);
      }
      this.refreshMarkers();
    });
  }

  private createMap() {
    const map = L.map(this.container().nativeElement, { worldCopyJump: true, zoomSnap: 0.5 });
    map.on('click', () => this.closePanel());
    map.on('zoomend', () => this.refreshMarkers());
    this.tiles.on('tileerror', () => this.tileError.set(true)).addTo(map);
    this.markers.addTo(map);
    return map.setView([25, 10], 2);
  }

  private refreshMarkers() {
    this.selected.set([]);
    this.selectedMarker = undefined;
    this.markers.clearLayers();
    if (!this.map || !this.recipes.hasValue()) return;
    const groups = mapGroups(this.map, this.recipes.value());
    for (const group of groups) this.addMarker(group, groups.length <= 6);
  }

  private addMarker({ center, recipes, label, nextZoom, areaCount }: MapGroup, showNames: boolean) {
    const cluster = nextZoom !== null;
    const count = recipes.length;
    const heading = areaCount > 1 ? `${label} + ${areaCount - 1} more` : label;
    const title = `${heading} · ${count} ${count === 1 ? 'recipe' : 'recipes'}`;
    const icon = L.divIcon({
      className: cluster ? 'recipe-map-cluster' : 'recipe-map-pin',
      html: String(count),
      iconSize: cluster ? [42, 42] : [36, 36],
      iconAnchor: cluster ? [21, 21] : [18, 36],
    });
    const marker = L.marker(center, { icon, title });
    if (cluster) {
      const tooltip = document.createElement('span');
      const permanent = showNames && areaCount === 1 && label.length <= 18;
      tooltip.textContent = permanent ? label : title;
      marker.bindTooltip(tooltip, {
        direction: 'top',
        offset: [0, -22],
        permanent,
        className: 'recipe-map-label',
      });
    }
    marker
      // Two quick taps on consecutive groups must not also zoom the underlying map.
      .on('dblclick', (event) => L.DomEvent.stopPropagation(event))
      .on('click', () => {
        if (nextZoom !== null) {
          this.map?.setView(center, nextZoom, { animate: false });
          return;
        }
        this.selectedMarker = marker;
        this.selected.set(recipes);
      })
      .addTo(this.markers);
    marker
      .getElement()
      ?.setAttribute('aria-label', title + (cluster ? '. Zoom in' : '. Show recipes'));
  }

  protected closePanel() {
    this.selected.set([]);
    this.selectedMarker?.getElement()?.focus({ preventScroll: true });
    this.selectedMarker = undefined;
  }

  protected showAll() {
    if (!this.recipes.hasValue() || !this.recipes.value().length) return;
    this.closePanel();
    this.map?.fitBounds(recipeBounds(this.recipes.value()), {
      padding: [42, 42],
      maxZoom: 9,
      animate: false,
    });
  }

  protected retryTiles() {
    this.tileError.set(false);
    this.tiles.redraw();
  }

  ngOnDestroy() {
    this.map?.remove();
  }
}
