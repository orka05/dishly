package com.dishly.repository.impl;

import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import com.dishly.dto.RecipeCard;
import com.dishly.repository.ProfileRecipeRepository;

/** Recipe cards shown on a user profile, read from the {@code recipe_cards} view. */
@Repository
public class ProfileRecipeRepositoryImpl implements ProfileRecipeRepository {

	private final JdbcTemplate jdbcTemplate;

	public ProfileRecipeRepositoryImpl(JdbcTemplate jdbcTemplate) {
		this.jdbcTemplate = jdbcTemplate;
	}

	@Override
	public List<RecipeCard> findByAuthor(long authorId) {
		return jdbcTemplate.query("""
				SELECT id, title, cover_image_path, total_minutes, servings,
				       average_rating, rating_count, created_at
				FROM recipe_cards
				WHERE author_id = ?
				ORDER BY created_at DESC, id DESC
				""", RecipeCardRowMapper.INSTANCE, authorId);
	}

	@Override
	public List<RecipeCard> findFavorites(long userId) {
		return jdbcTemplate.query("""
				SELECT card.id, card.title, card.cover_image_path, card.total_minutes, card.servings,
				       card.average_rating, card.rating_count, card.created_at
				FROM favorite_recipes favorite
				JOIN recipe_cards card ON card.id = favorite.recipe_id
				WHERE favorite.user_id = ?
				ORDER BY favorite.created_at DESC, card.id DESC
				""", RecipeCardRowMapper.INSTANCE, userId);
	}

	@Override
	public boolean saveFavorite(long userId, long recipeId) {
		return Boolean.TRUE.equals(jdbcTemplate.queryForObject("""
				WITH selected_recipe AS (
				    SELECT id FROM recipes WHERE id = ? FOR KEY SHARE
				),
				saved_favorite AS (
				    INSERT INTO favorite_recipes (user_id, recipe_id)
				    SELECT ?, id FROM selected_recipe
				    ON CONFLICT (user_id, recipe_id) DO NOTHING
				)
				SELECT EXISTS (SELECT 1 FROM selected_recipe)
				""", Boolean.class, recipeId, userId));
	}

	@Override
	public void deleteFavorite(long userId, long recipeId) {
		jdbcTemplate.update("DELETE FROM favorite_recipes WHERE user_id = ? AND recipe_id = ?", userId, recipeId);
	}

	/** Deletes the recipe only if it belongs to the given author. Returns whether a recipe was deleted. */
	@Override
	public boolean deleteOwnRecipe(long recipeId, long authorId) {
		return jdbcTemplate.update("DELETE FROM recipes WHERE id = ? AND author_id = ?", recipeId, authorId) == 1;
	}
}
