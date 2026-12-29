import * as L from 'leaflet';
import type { RecipeMarker } from '../../core/models/recipe.models';

const REGION_ZOOM = 5.5;
const PLACE_ZOOM = 7.5;
const PIN_SPACING = 50;

export interface MapGroup {
  center: L.LatLng;
  recipes: RecipeMarker[];
  label: string;
  areaCount: number;
  nextZoom: number | null;
}

type Pin = MapGroup & { point: L.Point };

// A marker can only overlap its own cell or one of the eight neighbours.
function overlappingPin(cells: Map<string, Pin>, point: L.Point, x: number, y: number) {
  for (let dx = -1; dx <= 1; dx++) {
    for (let dy = -1; dy <= 1; dy++) {
      const pin = cells.get(`${x + dx}:${y + dy}`);
      if (
        pin &&
        Math.abs(pin.point.x - point.x) < PIN_SPACING &&
        Math.abs(pin.point.y - point.y) < PIN_SPACING
      )
        return pin;
    }
  }
  return undefined;
}

function groupKey(recipe: RecipeMarker, zoom: number) {
  if (zoom < REGION_ZOOM && recipe.country) return recipe.country.toLowerCase();
  if (zoom < PLACE_ZOOM && recipe.region) {
    return JSON.stringify([recipe.country, recipe.region]).toLowerCase();
  }
  return `${recipe.latitude},${recipe.longitude}`;
}

export function recipeBounds(recipes: RecipeMarker[]) {
  return L.latLngBounds(recipes.map((r): L.LatLngTuple => [r.latitude, r.longitude]));
}

export function mapGroups(map: L.Map, recipes: RecipeMarker[]): MapGroup[] {
  const zoom = map.getZoom();
  const places = new Map<string, RecipeMarker[]>();
  for (const recipe of recipes) {
    const key = groupKey(recipe, zoom);
    const group = places.get(key);
    if (group) group.push(recipe);
    else places.set(key, [recipe]);
  }

  // Nearby countries can overlap on the world map. Keep the largest group's
  // anchor stable and split the neighbours as soon as there is room.
  const pins: MapGroup[] = [];
  const cells = new Map<string, Pin>();
  for (const group of [...places.values()].sort((a, b) => b.length - a.length)) {
    const first = group[0];
    const center = recipeBounds(group).getCenter();
    const point = map.project(center, zoom);
    const country = zoom < REGION_ZOOM && first.country;
    const region = zoom < PLACE_ZOOM && first.region;
    const label = country || region || first.location || 'Recipe location';
    const x = Math.floor(point.x / PIN_SPACING);
    const y = Math.floor(point.y / PIN_SPACING);
    const nearby = overlappingPin(cells, point, x, y);
    if (nearby) {
      for (const recipe of group) nearby.recipes.push(recipe);
      nearby.areaCount++;
      nearby.nextZoom = zoom === map.getMaxZoom() ? null : Math.min(zoom + 1, map.getMaxZoom());
    } else {
      const pin = {
        point,
        center,
        label,
        areaCount: 1,
        recipes: group,
        nextZoom: country ? REGION_ZOOM : region ? PLACE_ZOOM : null,
      };
      pins.push(pin);
      cells.set(`${x}:${y}`, pin);
    }
  }
  return pins;
}
