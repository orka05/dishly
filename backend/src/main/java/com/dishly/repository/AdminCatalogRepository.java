package com.dishly.repository;

import com.dishly.dto.CatalogEntry;
import com.dishly.dto.CatalogIngredient;
import com.dishly.dto.CatalogItem;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface AdminCatalogRepository {

	/** Lists catalog entries with usage counts and examples where available. */
	List<CatalogItem> list(Catalog catalog);

	/** Lists ingredients with their link status for the specified allergen. */
	List<CatalogIngredient> ingredients(String allergenCode);

	/** Returns the IDs of ingredients linked to the allergen. */
	Set<Long> linkedIngredientIds(String code);

	/** Replaces an allergen's ingredient links and returns the number of links inserted. */
	int replaceAllergenIngredients(String code, Set<Long> ids);

	/** Inserts an entry into the requested catalog. */
	void insert(Catalog catalog, CatalogEntry entry);

	/** Updates the entry's name and modification timestamp and returns the affected row count. */
	int update(Catalog catalog, CatalogEntry entry);

	/** Locks the entry for update and returns its current name if it exists. */
	Optional<String> lockName(Catalog catalog, String code);

	/** Deletes the entry and returns the affected row count. */
	int delete(Catalog catalog, String code);

	enum Catalog {
		MEAL_TYPES,
		DISH_TYPES,
		DIET_TYPES,
		PREPARATION_TYPES,
		INGREDIENT_CATEGORIES,
		ALLERGENS
	}
}
