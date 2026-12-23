package com.dishly.repository.impl;

import com.dishly.dto.CategorySuggestion;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.sql.Types;
import java.util.List;
import java.util.Optional;
import com.dishly.repository.CategorySuggestionRepository;
import java.util.UUID;

@Repository
public class CategorySuggestionRepositoryImpl implements CategorySuggestionRepository {
	private final JdbcClient jdbc;

	public CategorySuggestionRepositoryImpl(JdbcClient jdbc) {
		this.jdbc = jdbc;
	}

	@Override
	public List<IngredientOption> ingredients() {
		return jdbc.sql("""
				SELECT i.id, i.name, i.brand, c.name AS category
				FROM ingredients i
				JOIN ingredient_categories c ON c.code = i.category_code
				ORDER BY lower(i.name), i.brand, i.id
				""").query(IngredientOption.class).list();
	}

	@Override
	public Optional<UUID> submit(long userId, long ingredientId, String name, String explanation) {
		return jdbc.sql("""
				INSERT INTO ingredient_category_suggestions (ingredient_id, suggested_by, name, explanation)
				SELECT id, :userId, :name, :explanation FROM ingredients WHERE id = :ingredientId RETURNING id
				""").param("userId", userId).param("ingredientId", ingredientId).param("name", name)
				.param("explanation", explanation, Types.VARCHAR).query(UUID.class).optional();
	}

	@Override
	public List<CategorySuggestion> list() {
		return jdbc.sql("""
				SELECT s.id, s.name, i.name AS ingredient, u.username AS author,
				       s.explanation, s.status, s.created_at, s.approved_name
				FROM ingredient_category_suggestions s
				JOIN ingredients i ON i.id = s.ingredient_id
				LEFT JOIN app_users u ON u.id = s.suggested_by
				ORDER BY s.created_at DESC, s.id
				""").query(CategorySuggestion.class).list();
	}

	@Override
	public Optional<ReviewTarget> lock(UUID id) {
		return jdbc.sql("""
				SELECT ingredient_id, status
				FROM ingredient_category_suggestions
				WHERE id = :id
				FOR UPDATE
				""").param("id", id).query(ReviewTarget.class).optional();
	}

	@Override
	public void assignCategory(long ingredientId, String categoryCode) {
		jdbc.sql("UPDATE ingredients SET category_code = :code WHERE id = :id")
				.param("code", categoryCode).param("id", ingredientId).update();
	}

	@Override
	public void recordDecision(UUID id, String status, String approvedName) {
		jdbc.sql("""
				UPDATE ingredient_category_suggestions
				SET status = :status, reviewed_at = now(), approved_name = :approvedName
				WHERE id = :id
				""").param("status", status).param("approvedName", approvedName, Types.VARCHAR)
				.param("id", id).update();
	}

}
