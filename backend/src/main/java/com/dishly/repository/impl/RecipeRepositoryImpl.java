package com.dishly.repository.impl;

import java.util.Optional;
import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import com.dishly.dto.MapArea;
import com.dishly.dto.PantryRecipes;
import com.dishly.dto.RecipeCard;
import com.dishly.dto.RecipeMarker;
import com.dishly.dto.RecipeDetails.Ingredient;
import com.dishly.repository.RecipeRepository;
import com.dishly.dto.RecipeDetails.Step;

@Repository
public class RecipeRepositoryImpl implements RecipeRepository {

    private final JdbcTemplate jdbcTemplate;

    public RecipeRepositoryImpl(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

	@Override
	public List<MapArea> findMapAreas() {
		return jdbcTemplate.query("""
				WITH areas AS (
				    SELECT country, NULL AS region, latitude, longitude FROM locations WHERE country IS NOT NULL
				    UNION ALL
				    SELECT country, region, latitude, longitude FROM locations WHERE region IS NOT NULL
				)
				SELECT min(country) AS country, min(region) AS region,
				       min(latitude) AS south, min(longitude) AS west,
				       max(latitude) AS north, max(longitude) AS east
				FROM areas
				WHERE latitude IS NOT NULL AND longitude IS NOT NULL
				GROUP BY lower(country), lower(region)
				ORDER BY country, region NULLS FIRST
				""", (row, index) -> new MapArea(row.getString("country"), row.getString("region"),
						row.getDouble("south"), row.getDouble("west"), row.getDouble("north"), row.getDouble("east")));
	}

	@Override
	public List<RecipeMarker> findMarkers(RecipeMarker.Source source, String country, String region) {
		// Use the public region captured at publication, never the author's current profile.
		String locationKey = switch (source) {
			case AUTHOR -> "author_location_id";
			case ORIGIN -> "origin_location_id";
		};
		return jdbcTemplate.query("""
				SELECT r.id, r.title, concat_ws(', ', coalesce(l.city, l.region), l.country) AS location,
				       l.country, l.region, l.latitude, l.longitude, c.cover_image_path, c.author_username, c.dish_type,
				       nullif(concat_ws(', ', o.city, nullif(o.region, o.city), o.country), '') AS origin,
				       c.average_rating
				FROM recipes r
				JOIN locations l ON l.id = r.%s
				JOIN recipe_cards c ON c.id = r.id
				LEFT JOIN locations o ON o.id = r.origin_location_id
				WHERE l.latitude IS NOT NULL AND l.longitude IS NOT NULL
				  AND (CAST(? AS text) IS NULL OR lower(l.country) = lower(?))
				  AND (CAST(? AS text) IS NULL OR lower(l.region) = lower(?))
				ORDER BY r.title, r.id
				""".formatted(locationKey), (row, index) -> new RecipeMarker(row.getLong("id"),
						row.getString("title"), row.getString("location"),
						row.getString("country"), row.getString("region"),
						row.getDouble("latitude"), row.getDouble("longitude"), row.getString("cover_image_path"),
						row.getString("author_username"), row.getString("dish_type"), row.getString("origin"),
						row.getBigDecimal("average_rating")), country, country, region, region);
	}

    @Override
    public List<RecipeCard> getAllCards() {
        return jdbcTemplate.query("""
                SELECT id, author_id, title, cover_image_path, total_minutes, servings,
                       average_rating, rating_count, created_at
                FROM recipe_cards
                ORDER BY created_at DESC, id DESC
                """, RecipeCardRowMapper.INSTANCE);
    }
    
    @Override
    public List<RecipeCard> getCardsSortedByRating() {
        return jdbcTemplate.query("""
                SELECT id, author_id, title, cover_image_path, total_minutes, servings,
                       average_rating, rating_count, created_at
                FROM recipe_cards
                ORDER BY average_rating DESC NULLS LAST, id DESC
                """, RecipeCardRowMapper.INSTANCE);
    }

    @Override
    public Optional<RecipeSummary> findSummaryById(long id) {
        return jdbcTemplate.query("""
                SELECT c.id, c.author_id, c.title, c.cover_image_path, c.total_minutes, c.servings,
                       c.average_rating, c.rating_count, c.created_at, r.story,
                       author.username AS author_username,
                       (author.role = 'USER' AND author.activated_at IS NOT NULL) AS author_profile_available
                FROM recipe_cards c
                JOIN recipes r ON r.id = c.id
                JOIN app_users author ON author.id = r.author_id
                WHERE c.id = ?
                """, (row, index) -> new RecipeSummary(
                        RecipeCardRowMapper.INSTANCE.mapRow(row, index),
                        row.getString("story"),
                        row.getString("author_username"),
                        row.getBoolean("author_profile_available")
                ), id).stream().findFirst();
    }

    @Override
    public List<Ingredient> findIngredientsByRecipeId(long id) {
        return jdbcTemplate.query("""
                SELECT i.id, ri.position, i.name, i.default_unit_code, ri.quantity, ri.unit_code, u.name AS unit, ri.notes
                FROM recipe_ingredients ri
                JOIN ingredients i ON i.id = ri.ingredient_id
                LEFT JOIN measurement_units u ON u.code = ri.unit_code
                WHERE ri.recipe_id = ?
                ORDER BY ri.position
                """, (row, index) -> new Ingredient(
                        row.getLong("id"),
                        row.getInt("position"),
                        row.getString("name"),
                        row.getString("default_unit_code"),
                        row.getBigDecimal("quantity"),
                        row.getString("unit_code"),
                        row.getString("unit"),
                        row.getString("notes")
                ), id);
    }

    @Override
    public List<Step> findStepsByRecipeId(long id) {
        return jdbcTemplate.query("""
                SELECT position, title, instructions, preparation_type_code, duration_minutes
                FROM recipe_steps
                WHERE recipe_id = ?
                ORDER BY position
                """, (row, index) -> new Step(
                        row.getInt("position"),
                        row.getString("title"),
                        row.getString("instructions"),
                        row.getString("preparation_type_code"),
                        row.getObject("duration_minutes", Integer.class)
                ), id);
    }

    @Override
    public List<PantryRecipes.Ingredient> findUserIngredients(long userId) {
        return jdbcTemplate.query("""
                SELECT i.id, i.name
                FROM user_ingredients ui
                JOIN ingredients i ON i.id = ui.ingredient_id
                WHERE ui.user_id = ?
                ORDER BY lower(i.name), i.id
                """, (row, index) -> new PantryRecipes.Ingredient(
                        row.getLong("id"), row.getString("name")
                ), userId);
    }

    @Override
    public List<RecipeCard> findCardsByUserIngredients(long userId) {
        return jdbcTemplate.query("""
                SELECT c.id, c.author_id, c.title, c.cover_image_path, c.total_minutes, c.servings,
                       c.average_rating, c.rating_count, c.created_at
                FROM recipe_cards c
                WHERE EXISTS (
                    SELECT 1 FROM recipe_ingredients ri WHERE ri.recipe_id = c.id
                )
                AND NOT EXISTS (
                    SELECT 1 FROM recipe_ingredients ri
                    WHERE ri.recipe_id = c.id
                    AND NOT EXISTS (
                        SELECT 1 FROM user_ingredients ui
                        WHERE ui.user_id = ? AND ui.ingredient_id = ri.ingredient_id
                    )
                )
                ORDER BY c.average_rating DESC NULLS LAST, c.id DESC
                """, RecipeCardRowMapper.INSTANCE, userId);
    }
}
