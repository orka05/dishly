package com.dishly.dto;

import java.util.List;

/** Everything the recipe form needs to fill its selects and the ingredient picker. */
public record RecipeFormOptions(
		List<CatalogEntry> mealTypes,
		List<CatalogEntry> dishTypes,
		List<CatalogEntry> dietTypes,
		List<CatalogEntry> preparationTypes,
		List<CatalogEntry> units,
		List<IngredientOption> ingredients) {

	public record IngredientOption(
			long id,
			String name,
			String brand,
			String category,
			String defaultUnitCode,
			List<String> allergens) {}
}
