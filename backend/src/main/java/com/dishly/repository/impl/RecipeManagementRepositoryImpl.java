package com.dishly.repository.impl;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.BiFunction;
import java.util.stream.IntStream;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import com.dishly.dto.CatalogEntry;
import com.dishly.dto.RecipeFormOptions.IngredientOption;
import com.dishly.dto.RecipeRequest;
import com.dishly.repository.RecipeManagementRepository;

@Repository
public class RecipeManagementRepositoryImpl implements RecipeManagementRepository {

	private final JdbcTemplate jdbcTemplate;

	public RecipeManagementRepositoryImpl(JdbcTemplate jdbcTemplate) {
		this.jdbcTemplate = jdbcTemplate;
	}

	@Override
	public List<CatalogEntry> findCatalog(Catalog catalog) {
		return jdbcTemplate.query("SELECT code, name FROM " + catalog.table() + " ORDER BY name, code",
				(row, index) -> new CatalogEntry(row.getString("code"), row.getString("name")));
	}

	@Override
	public List<IngredientOption> findIngredients() {
		return jdbcTemplate.query("""
				SELECT ingredient.id, ingredient.name, ingredient.brand, category.name AS category,
				       ingredient.default_unit_code,
				       coalesce(array_agg(allergen.name ORDER BY allergen.name)
				                FILTER (WHERE allergen.code IS NOT NULL), '{}') AS allergens
				FROM ingredients ingredient
				JOIN ingredient_categories category ON category.code = ingredient.category_code
				LEFT JOIN ingredient_allergens link ON link.ingredient_id = ingredient.id
				LEFT JOIN allergens allergen ON allergen.code = link.allergen_code
				GROUP BY ingredient.id, category.name
				ORDER BY lower(ingredient.name), ingredient.id
				""", (row, index) -> new IngredientOption(
						row.getLong("id"),
						row.getString("name"),
						row.getString("brand"),
						row.getString("category"),
						row.getString("default_unit_code"),
						List.of((String[]) row.getArray("allergens").getArray())));
	}

	@Override
	public boolean containsAll(Catalog catalog, Collection<String> codes) {
		return codes.isEmpty() || count("SELECT count(*) FROM " + catalog.table() + " WHERE code = ANY (?)",
				codes.stream().distinct().toArray(String[]::new));
	}

	@Override
	public boolean containsAllIngredients(Collection<Long> ingredientIds) {
		return ingredientIds.isEmpty() || count("SELECT count(*) FROM ingredients WHERE id = ANY (?)",
				ingredientIds.stream().distinct().toArray(Long[]::new));
	}

	private boolean count(String sql, Object[] values) {
		Integer found = jdbcTemplate.queryForObject(sql, Integer.class, (Object) values);
		return found != null && found == values.length;
	}

	@Override
	public Optional<Origin> findOrigin(String country, String region, String city) {
		// A missing region still matches a known city, and places with coordinates are preferred so the recipe
		// can be shown on the map.
		return jdbcTemplate.query("""
				SELECT id, latitude IS NOT NULL AS mapped FROM locations
				WHERE lower(country) IS NOT DISTINCT FROM lower(?)
				  AND lower(city) IS NOT DISTINCT FROM lower(?)
				  AND ((?::text IS NULL AND ?::text IS NOT NULL AND latitude IS NOT NULL)
				       OR lower(region) IS NOT DISTINCT FROM lower(?))
				ORDER BY latitude IS NULL, id
				LIMIT 1
				""", (row, index) -> new Origin(row.getLong("id"), row.getBoolean("mapped")),
				country, city, region, city, region).stream().findFirst();
	}

	@Override
	public long insertOrigin(String country, String region, String city, double latitude, double longitude) {
		return jdbcTemplate.queryForObject("""
				INSERT INTO locations (country, region, city, latitude, longitude)
				VALUES (?, ?, ?, ?, ?) RETURNING id
				""", Long.class, country, region, city, latitude, longitude);
	}

	@Override
	public void setCoordinates(long id, double latitude, double longitude) {
		jdbcTemplate.update("UPDATE locations SET latitude = ?, longitude = ? WHERE id = ? AND latitude IS NULL",
				latitude, longitude, id);
	}

	@Override
	public long insert(long authorId, NewRecipe recipe) {
		long recipeId = jdbcTemplate.queryForObject("""
				INSERT INTO recipes (author_id, title, meal_type_code, dish_type_code, diet_type_code, servings,
				    total_minutes, cover_image_path, video_location, story, origin_location_id)
				VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
				RETURNING id
				""", Long.class, authorId, recipe.title(), recipe.mealTypeCode(), recipe.dishTypeCode(),
				recipe.dietTypeCode(), recipe.servings(), recipe.totalMinutes(), recipe.coverImagePath(),
				recipe.videoLocation(), recipe.story(), recipe.originLocationId());
		insertContents(recipeId, recipe);
		return recipeId;
	}

	@Override
	public void update(long recipeId, NewRecipe recipe) {
		jdbcTemplate.update("""
				UPDATE recipes
				SET title = ?, meal_type_code = ?, dish_type_code = ?, diet_type_code = ?, servings = ?,
				    total_minutes = ?, cover_image_path = ?, video_location = ?, story = ?, origin_location_id = ?
				WHERE id = ?
				""", recipe.title(), recipe.mealTypeCode(), recipe.dishTypeCode(), recipe.dietTypeCode(),
				recipe.servings(), recipe.totalMinutes(), recipe.coverImagePath(), recipe.videoLocation(),
				recipe.story(), recipe.originLocationId(), recipeId);
		// Deleting the steps also deletes their photos.
		jdbcTemplate.update("DELETE FROM recipe_images WHERE recipe_id = ?", recipeId);
		jdbcTemplate.update("DELETE FROM recipe_steps WHERE recipe_id = ?", recipeId);
		jdbcTemplate.update("DELETE FROM recipe_ingredients WHERE recipe_id = ?", recipeId);
		insertContents(recipeId, recipe);
	}

	/** Inserts the ingredients, steps and photos of a recipe, numbering them from 1 in the given order. */
	private void insertContents(long recipeId, NewRecipe recipe) {
		batchInsert("""
				INSERT INTO recipe_ingredients (recipe_id, position, ingredient_id, quantity, unit_code, notes)
				VALUES (?, ?, ?, ?, ?, ?)
				""", positioned(recipe.ingredients(), (ingredient, position) -> new Object[] {
						recipeId, position, ingredient.ingredientId(), ingredient.quantity(), ingredient.unitCode(),
						ingredient.notes() }));

		batchInsert("""
				INSERT INTO recipe_steps (recipe_id, position, title, instructions, preparation_type_code,
				    duration_minutes)
				VALUES (?, ?, ?, ?, ?, ?)
				""", positioned(recipe.steps(), (step, position) -> new Object[] {
						recipeId, position, step.title(), step.instructions(), step.preparationTypeCode(),
						step.durationMinutes() }));

		List<Object[]> stepImages = new ArrayList<>();
		for (int step = 0; step < recipe.steps().size(); step++) {
			int stepPosition = step + 1;
			stepImages.addAll(positioned(recipe.steps().get(step).imagePaths(),
					(path, position) -> new Object[] { recipeId, stepPosition, position, path }));
		}
		batchInsert("""
				INSERT INTO recipe_step_images (recipe_id, step_position, position, image_path)
				VALUES (?, ?, ?, ?)
				""", stepImages);

		batchInsert("INSERT INTO recipe_images (recipe_id, position, image_path) VALUES (?, ?, ?)",
				positioned(recipe.imagePaths(), (path, position) -> new Object[] { recipeId, position, path }));
	}

	@Override
	public Optional<RecipeRequest> findEditable(long recipeId, long authorId) {
		return jdbcTemplate.query("""
				SELECT recipe.title, recipe.meal_type_code, recipe.dish_type_code, recipe.diet_type_code,
				       recipe.servings, recipe.total_minutes, recipe.cover_image_path, recipe.video_location,
				       recipe.story, origin.country, origin.region, origin.city
				FROM recipes recipe
				LEFT JOIN locations origin ON origin.id = recipe.origin_location_id
				WHERE recipe.id = ? AND recipe.author_id = ?
				""", (row, index) -> new RecipeRequest(
						row.getString("title"),
						row.getString("meal_type_code"),
						row.getString("dish_type_code"),
						row.getString("diet_type_code"),
						row.getInt("servings"),
						row.getInt("total_minutes"),
						findEditableIngredients(recipeId),
						findEditableSteps(recipeId),
						null,
						row.getString("country"),
						row.getString("region"),
						row.getString("city"),
						row.getString("story"),
						row.getString("cover_image_path"),
						jdbcTemplate.queryForList(
								"SELECT image_path FROM recipe_images WHERE recipe_id = ? ORDER BY position",
								String.class, recipeId),
						// The service tells uploaded videos apart from video links.
						row.getString("video_location")), recipeId, authorId).stream().findFirst();
	}

	private List<RecipeRequest.Ingredient> findEditableIngredients(long recipeId) {
		return jdbcTemplate.query("""
				SELECT ingredient_id, quantity, unit_code, notes
				FROM recipe_ingredients
				WHERE recipe_id = ?
				ORDER BY position
				""", (row, index) -> new RecipeRequest.Ingredient(
						row.getLong("ingredient_id"),
						row.getBigDecimal("quantity"),
						row.getString("unit_code"),
						row.getString("notes")), recipeId);
	}

	private List<RecipeRequest.Step> findEditableSteps(long recipeId) {
		return jdbcTemplate.query("""
				SELECT step.title, step.instructions, step.preparation_type_code, step.duration_minutes,
				       coalesce(array_agg(image.image_path ORDER BY image.position)
				                FILTER (WHERE image.image_path IS NOT NULL), '{}') AS photos
				FROM recipe_steps step
				LEFT JOIN recipe_step_images image
				       ON image.recipe_id = step.recipe_id AND image.step_position = step.position
				WHERE step.recipe_id = ?
				GROUP BY step.recipe_id, step.position
				ORDER BY step.position
				""", (row, index) -> new RecipeRequest.Step(
						row.getString("title"),
						row.getString("instructions"),
						row.getString("preparation_type_code"),
						row.getObject("duration_minutes", Integer.class),
						0,
						List.of((String[]) row.getArray("photos").getArray())), recipeId);
	}

	@Override
	public Optional<Set<String>> lockMedia(long recipeId, long authorId) {
		boolean found = !jdbcTemplate.queryForList("SELECT id FROM recipes WHERE id = ? AND author_id = ? FOR UPDATE",
				Long.class, recipeId, authorId).isEmpty();
		if (!found) {
			return Optional.empty();
		}
		return Optional.of(new HashSet<>(jdbcTemplate.queryForList("""
				SELECT cover_image_path FROM recipes WHERE id = ?
				UNION ALL SELECT video_location FROM recipes WHERE id = ? AND video_location IS NOT NULL
				UNION ALL SELECT image_path FROM recipe_images WHERE recipe_id = ?
				UNION ALL SELECT image_path FROM recipe_step_images WHERE recipe_id = ?
				""", String.class, recipeId, recipeId, recipeId, recipeId)));
	}

	@Override
	public Optional<List<String>> deleteOwnRecipe(long recipeId, long authorId) {
		// Every statement in a WITH query sees the same snapshot, so the media of the deleted recipe can still be
		// read even though the cascade removes its image rows.
		List<String> paths = jdbcTemplate.queryForList("""
				WITH deleted AS (
				    DELETE FROM recipes WHERE id = ? AND author_id = ?
				    RETURNING id, cover_image_path, video_location
				)
				SELECT cover_image_path FROM deleted
				UNION ALL SELECT video_location FROM deleted WHERE video_location IS NOT NULL
				UNION ALL SELECT image_path FROM recipe_images WHERE recipe_id IN (SELECT id FROM deleted)
				UNION ALL SELECT image_path FROM recipe_step_images WHERE recipe_id IN (SELECT id FROM deleted)
				""", String.class, recipeId, authorId);
		// Every recipe has a cover photo, so an empty result means nothing was deleted.
		return paths.isEmpty() ? Optional.empty() : Optional.of(paths);
	}

	private void batchInsert(String sql, List<Object[]> rows) {
		if (!rows.isEmpty()) {
			jdbcTemplate.batchUpdate(sql, rows);
		}
	}

	/** Maps items to rows, passing each item's 1-based position. */
	private static <T> List<Object[]> positioned(List<T> items, BiFunction<T, Integer, Object[]> row) {
		return IntStream.range(0, items.size()).mapToObj(index -> row.apply(items.get(index), index + 1)).toList();
	}
}
