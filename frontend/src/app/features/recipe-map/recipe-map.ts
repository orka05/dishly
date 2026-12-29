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
      this.selected.set([]);
      this.selectedMarker = undefined;
      this.markers.clearLayers();
      const area = this.area();
      if (area) {
        this.map.fitBounds(
          [
            [area.south, area.west],
            [area.north, area.east],
          ],
          {
            padding: [42, 42],
            maxZoom: area.region ? 9 : 6,
            animate: false,
          },
        );
      }
      if (!this.recipes.hasValue()) return;

      const places = new Map<string, RecipeMarker[]>();
      for (const recipe of this.recipes.value()) {
        const key = `${recipe.latitude},${recipe.longitude}`;
        const group = places.get(key);
        if (group) group.push(recipe);
        else places.set(key, [recipe]);
      }
      for (const group of places.values()) {
        this.addMarker(group);
      }
      if (area) return;
      if (places.size) {
        this.showAll();
      } else {
        this.map.setView([25, 10], 2);
      }
    });
  }

  private createMap() {
    const map = L.map(this.container().nativeElement, { worldCopyJump: true });
    map.on('click', () => this.closePanel());
    this.tiles.on('tileerror', () => this.tileError.set(true)).addTo(map);
    this.markers.addTo(map);
    return map.setView([25, 10], 2);
  }

  private addMarker(group: RecipeMarker[]) {
    const { latitude, longitude, location } = group[0];
    const heading = location || 'Recipe location';

    const icon = L.divIcon({
      className: 'recipe-map-pin',
      html: String(group.length),
      iconSize: [36, 36],
      iconAnchor: [18, 36],
    });
    const marker = L.marker([latitude, longitude], { icon, title: `${heading} (${group.length})` });
    marker
      .on('click', () => {
        this.selectedMarker = marker;
        this.selected.set(group);
      })
      .addTo(this.markers);
  }

  protected closePanel() {
    this.selected.set([]);
    this.selectedMarker?.getElement()?.focus({ preventScroll: true });
    this.selectedMarker = undefined;
  }

  protected showAll() {
    this.closePanel();
    this.map?.fitBounds(this.markers.getBounds(), {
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
