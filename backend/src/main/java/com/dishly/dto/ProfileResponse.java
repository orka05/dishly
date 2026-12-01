package com.dishly.dto;

import java.util.List;

/** Public profile. Favorites are private and are served separately to the owner. */
public record ProfileResponse(
		String username,
		String avatarUrl,
		LocationResponse location,
		String bio,
		int recipeCount,
		List<RecipeCard> recipes) {
}