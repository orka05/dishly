package com.dishly.service;

import com.dishly.dto.CategorySuggestion;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
@Transactional
class CategorySuggestionServiceTests {
	@Autowired
	private CategorySuggestionService service;

	@Autowired
	private JdbcClient jdbc;

	@Test
	void approvalCreatesCategoryAndMovesIngredient() {
		var id = createSuggestion();
		var name = "Test category " + id;

		service.approve(id, " " + name + " ");

		var suggestion = findSuggestion(id);
		assertEquals("ACCEPTED", suggestion.status());
		assertEquals("Test suggestion", suggestion.name());
		assertEquals(name, suggestion.approvedName());
		assertEquals(name, ingredientCategory(id));
	}

	@Test
	void rejectionKeepsIngredientCategoryAndPreventsAnotherDecision() {
		var id = createSuggestion();
		var originalCategory = ingredientCategory(id);

		service.reject(id);

		var suggestion = findSuggestion(id);
		assertEquals("REJECTED", suggestion.status());
		assertNull(suggestion.approvedName());
		assertEquals(originalCategory, ingredientCategory(id));
		var error = assertThrows(ResponseStatusException.class,
				() -> service.approve(id, "Another category"));
		assertEquals(409, error.getStatusCode().value());
	}

	private UUID createSuggestion() {
		long ingredientId = jdbc.sql("""
				INSERT INTO ingredients (name, category_code, default_unit_code)
				VALUES ('Test ingredient', 'GRAINS', 'G') RETURNING id
				""").query(Long.class).single();
		return jdbc.sql("""
				INSERT INTO ingredient_category_suggestions (ingredient_id, name, explanation)
				VALUES (:ingredientId, 'Test suggestion', 'Test explanation') RETURNING id
				""").param("ingredientId", ingredientId).query(UUID.class).single();
	}

	private CategorySuggestion findSuggestion(UUID id) {
		return service.list().stream()
				.filter(suggestion -> suggestion.id().equals(id))
				.findFirst().orElseThrow();
	}

	private String ingredientCategory(UUID id) {
		return jdbc.sql("""
				SELECT c.name
				FROM ingredient_category_suggestions s
				JOIN ingredients i ON i.id = s.ingredient_id
				JOIN ingredient_categories c ON c.code = i.category_code
				WHERE s.id = :id
				""").param("id", id).query(String.class).single();
	}
}
