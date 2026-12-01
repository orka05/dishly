package com.dishly.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.OffsetDateTime;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.dishly.dto.RecipeCard;

@SpringBootTest
@Transactional
class FavoriteRecipeTests {

	@Autowired
	private ProfileService profiles;

	@Autowired
	private JdbcClient jdbc;

	@Test
	void savingIsPrivateAndPreservesTheOriginalFavoriteOnRetry() {
		long userId = createUser();
		long authorId = createUser();
		long recipeId = createRecipe(authorId);

		profiles.addFavorite(userId, recipeId);
		assertThat(profiles.getFavorites(userId)).extracting(RecipeCard::id).containsExactly(recipeId);
		assertThat(profiles.getFavorites(authorId)).isEmpty();

		var originalDate = OffsetDateTime.parse("2000-01-01T00:00:00Z");
		jdbc.sql("""
				UPDATE favorite_recipes SET created_at = :date
				WHERE user_id = :user AND recipe_id = :recipe
				""").param("date", originalDate).param("user", userId).param("recipe", recipeId).update();

		profiles.addFavorite(userId, recipeId);

		assertThat(profiles.getFavorites(userId)).extracting(RecipeCard::id).containsExactly(recipeId);
		var savedDate = jdbc.sql("""
				SELECT created_at FROM favorite_recipes WHERE user_id = :user AND recipe_id = :recipe
				""").param("user", userId).param("recipe", recipeId).query(OffsetDateTime.class).single();
		assertThat(savedDate.toInstant()).isEqualTo(originalDate.toInstant());
	}

	@Test
	void missingRecipeReturnsNotFound() {
		long userId = createUser();

		assertThatThrownBy(() -> profiles.addFavorite(userId, -1L))
				.isInstanceOfSatisfying(ResponseStatusException.class,
						error -> assertThat(error.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
		assertThat(profiles.getFavorites(userId)).isEmpty();
	}

	@Test
	void removingIsIdempotentAndKeepsOtherUsersFavorites() {
		long userId = createUser();
		long otherUserId = createUser();
		long recipeId = createRecipe(otherUserId);
		profiles.addFavorite(userId, recipeId);
		profiles.addFavorite(otherUserId, recipeId);

		profiles.removeFavorite(userId, recipeId);
		profiles.removeFavorite(userId, recipeId);

		assertThat(profiles.getFavorites(userId)).isEmpty();
		assertThat(profiles.getFavorites(otherUserId)).extracting(RecipeCard::id).containsExactly(recipeId);
	}

	private long createRecipe(long authorId) {
		return jdbc.sql("""
				INSERT INTO recipes (author_id, title, meal_type_code, dish_type_code, diet_type_code,
				    servings, total_minutes, cover_image_path)
				VALUES (:author, 'Test recipe',
				    (SELECT min(code) FROM meal_types),
				    (SELECT min(code) FROM dish_types),
				    (SELECT min(code) FROM diet_types), 1, 10, 'test.jpg')
				RETURNING id
				""").param("author", authorId).query(Long.class).single();
	}

	private long createUser() {
		var username = "favorite-test-" + UUID.randomUUID();
		return jdbc.sql("""
				INSERT INTO app_users (username, email, password_hash, activated_at)
				VALUES (:username, :email, 'test-hash', now())
				RETURNING id
				""").param("username", username).param("email", username + "@example.test")
				.query(Long.class).single();
	}
}
