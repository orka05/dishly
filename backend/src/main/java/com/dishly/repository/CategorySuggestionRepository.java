package com.dishly.repository;

import com.dishly.dto.CategorySuggestion;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.sql.Types;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class CategorySuggestionRepository {
	private final JdbcClient jdbc;

	public CategorySuggestionRepository(JdbcClient jdbc) {
		this.jdbc = jdbc;
	}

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

	public Optional<ReviewTarget> lock(UUID id) {
		return jdbc.sql("""
				SELECT ingredient_id, status
				FROM ingredient_category_suggestions
				WHERE id = :id
				FOR UPDATE
				""").param("id", id).query(ReviewTarget.class).optional();
	}

	public void assignCategory(long ingredientId, String categoryCode) {
		jdbc.sql("UPDATE ingredients SET category_code = :code WHERE id = :id")
				.param("code", categoryCode).param("id", ingredientId).update();
	}

	public void recordDecision(UUID id, String status, String approvedName) {
		jdbc.sql("""
				UPDATE ingredient_category_suggestions
				SET status = :status, reviewed_at = now(), approved_name = :approvedName
				WHERE id = :id
				""").param("status", status).param("approvedName", approvedName, Types.VARCHAR)
				.param("id", id).update();
	}

	public record ReviewTarget(long ingredientId, String status) {}
}
