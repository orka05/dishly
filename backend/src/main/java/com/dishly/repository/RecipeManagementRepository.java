package com.dishly.repository;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import com.dishly.dto.CatalogEntry;
import com.dishly.dto.RecipeFormOptions.IngredientOption;
import com.dishly.dto.RecipeRequest;

/** Writes recipes created by users and reads the lists the recipe form refers to. */
public interface RecipeManagementRepository {

	/** Admin-managed lists that a recipe refers to by code. */
	enum Catalog {
		MEAL_TYPES("meal_types"),
		DISH_TYPES("dish_types"),
		DIET_TYPES("diet_types"),
		PREPARATION_TYPES("preparation_types"),
		MEASUREMENT_UNITS("measurement_units");

		private final String table;

		Catalog(String table) {
			this.table = table;
		}

		public String table() {
			return table;
		}
	}

	/** Returns the entries of a catalog sorted by name. */
	List<CatalogEntry> findCatalog(Catalog catalog);

	/** Returns ingredients with their category, default unit and allergens, sorted by name. */
	List<IngredientOption> findIngredients();

	/** Reports whether every code exists in the catalog. */
	boolean containsAll(Catalog catalog, Collection<String> codes);

	/** Reports whether every ingredient ID exists. */
	boolean containsAllIngredients(Collection<Long> ingredientIds);

	record Origin(long id, boolean mapped) {}

	Optional<Origin> findOrigin(String country, String region, String city);

	long insertOrigin(String country, String region, String city, double latitude, double longitude);

	void setCoordinates(long id, double latitude, double longitude);

	/** Inserts a recipe with its ingredients, steps and photos and returns its ID. */
	long insert(long authorId, NewRecipe recipe);

	/** Replaces the data, ingredients, steps and photos of an existing recipe. */
	void update(long recipeId, NewRecipe recipe);

	/** Returns the author's recipe as form data, with its media as {@code existing...} paths. */
	Optional<RecipeRequest> findEditable(long recipeId, long authorId);

	/**
	 * Locks the author's recipe until the transaction ends and returns the paths of all its media, or empty if the
	 * author has no such recipe.
	 */
	Optional<Set<String>> lockMedia(long recipeId, long authorId);

	/** Deletes the author's recipe and returns the paths of its media, or empty if nothing was deleted. */
	Optional<List<String>> deleteOwnRecipe(long recipeId, long authorId);

	record NewRecipe(
			String title,
			String mealTypeCode,
			String dishTypeCode,
			String dietTypeCode,
			int servings,
			int totalMinutes,
			String coverImagePath,
			List<String> imagePaths,
			String videoLocation,
			String story,
			Long originLocationId,
			List<NewIngredient> ingredients,
			List<NewStep> steps) {}

	record NewIngredient(long ingredientId, BigDecimal quantity, String unitCode, String notes) {}

	record NewStep(String title, String instructions, String preparationTypeCode, Integer durationMinutes,
			List<String> imagePaths) {}
}
