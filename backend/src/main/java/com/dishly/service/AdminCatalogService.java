package com.dishly.service;

import com.dishly.dto.CatalogEntry;
import com.dishly.dto.CatalogIngredient;
import com.dishly.dto.CatalogItem;
import java.util.List;

public interface AdminCatalogService {

	/** Lists entries in the requested catalog with their usage statistics. */
	List<CatalogItem> list(String catalog);

	/** Lists ingredients and indicates which are linked to the specified allergen. */
	List<CatalogIngredient> ingredients(String allergenCode);

	/** Creates a named entry in the requested catalog. */
	CatalogEntry create(String catalog, String name);

	/** Creates a catalog entry and optionally links ingredients to a new allergen. */
	CatalogEntry create(String catalog, String name, List<Long> ingredientIds);

	/** Updates an entry in place or moves a recipe type to the requested catalog. */
	CatalogEntry update(String catalog, String code, String name, List<Long> ingredientIds, String targetCatalog);

	/** Deletes the entry identified by its catalog and code. */
	void delete(String catalog, String code);
}
