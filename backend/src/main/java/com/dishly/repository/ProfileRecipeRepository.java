package com.dishly.repository;

import java.time.OffsetDateTime;
import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import com.dishly.dto.RecipeCard;

/** Recipe cards shown on a user profile, read from the {@code recipe_cards} view. */
@Repository
public class ProfileRecipeRepository {

	private static final RowMapper<RecipeCard> CARD = (row, index) -> new RecipeCard(
			row.getLong("id"),
			row.getString("title"),
			row.getString("cover_image_path"),
			row.getInt("total_minutes"),
			row.getInt("servings"),
			row.getBigDecimal("average_rating"),
			row.getLong("rating_count"),
			row.getObject("created_at", OffsetDateTime.class));

	private final JdbcTemplate jdbcTemplate;

	public ProfileRecipeRepository(JdbcTemplate jdbcTemplate) {
		this.jdbcTemplate = jdbcTemplate;
	}

	public List<RecipeCard> findByAuthor(long authorId) {
		return jdbcTemplate.query("""
				SELECT id, title, cover_image_path, total_minutes, servings,
				       average_rating, rating_count, created_at
				FROM recipe_cards
				WHERE author_id = ?
				ORDER BY created_at DESC, id DESC
				""", CARD, authorId);
	}

	public List<RecipeCard> findFavorites(long userId) {
		return jdbcTemplate.query("""
				SELECT card.id, card.title, card.cover_image_path, card.total_minutes, card.servings,
				       card.average_rating, card.rating_count, card.created_at
				FROM favorite_recipes favorite
				JOIN recipe_cards card ON card.id = favorite.recipe_id
				WHERE favorite.user_id = ?
				ORDER BY favorite.created_at DESC, card.id DESC
				""", CARD, userId);
	}

	/** Deletes the recipe only if it belongs to the given author. Returns whether a recipe was deleted. */
	public boolean deleteOwnRecipe(long recipeId, long authorId) {
		return jdbcTemplate.update("DELETE FROM recipes WHERE id = ? AND author_id = ?", recipeId, authorId) == 1;
	}
}