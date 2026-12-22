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
import * as L from 'leaflet';
import { MapSource, RecipeMarker } from '../../core/models/recipe.models';
import { RecipeApi } from '../../core/recipe-api';
import { SiteNavigation } from '../../layout/site-navigation/site-navigation';

@Component({
  selector: 'app-recipe-map',
  imports: [SiteNavigation],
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

  protected readonly source = signal<MapSource>('AUTHOR');
  protected readonly tileError = signal(false);
  protected readonly recipes = rxResource({
    params: this.source,
    stream: ({ params }) => this.api.getMarkers(params),
  });

  constructor() {
    afterRenderEffect(() => {
      this.map ??= this.createMap();
      this.markers.clearLayers();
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
      if (places.size) {
        this.showAll();
      } else {
        this.map.setView([25, 10], 2);
      }
    });
  }

  private createMap() {
    const map = L.map(this.container().nativeElement, { worldCopyJump: true });
    this.tiles.on('tileerror', () => this.tileError.set(true)).addTo(map);
    this.markers.addTo(map);
    return map.setView([25, 10], 2);
  }

  private addMarker(group: RecipeMarker[]) {
    const { latitude, longitude, location } = group[0];
    const heading = location || 'Recipe location';
    const content = document.createElement('div');
    const title = document.createElement('strong');
    title.textContent = heading;
    content.append(title);
    for (const recipe of group) {
      const line = document.createElement('div');
      line.textContent = recipe.title;
      content.append(line);
    }

    const icon = L.divIcon({
      className: 'recipe-map-pin',
      html: String(group.length),
      iconSize: [36, 36],
      iconAnchor: [18, 36],
      popupAnchor: [0, -34],
    });
    L.marker([latitude, longitude], { icon, title: `${heading} (${group.length})` })
      .bindPopup(content, { maxHeight: 180, maxWidth: 220 })
      .addTo(this.markers);
  }

  protected showAll() {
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
