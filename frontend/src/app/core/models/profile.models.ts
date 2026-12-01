import { RecipeCard } from './recipe.models';

export interface LocationOption {
  id: number;
  /** For example "Novi Sad, Serbia". */
  label: string;
}

export interface UserProfile {
  username: string;
  avatarUrl: string | null;
  location: LocationOption | null;
  bio: string | null;
  recipeCount: number;
  recipes: RecipeCard[];
}

export interface UpdateProfileRequest {
  bio: string | null;
  locationId: number | null;
}

/** Changes made in the edit dialog. `avatar`: a new file, `null` to remove it, `undefined` to keep it. */
export interface ProfileChanges extends UpdateProfileRequest {
  avatar?: File | null;
}
