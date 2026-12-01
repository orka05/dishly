package com.dishly.service;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Transactional
class AdminCatalogServiceTests {
	@Autowired
	private AdminCatalogService catalogs;

	@Autowired
	private JdbcClient jdbc;

	@Test
	void allergenLinksDriveExamplesAndUsageAndCanBeRemoved() {
		Long ingredient = jdbc.sql("""
				INSERT INTO ingredients (name, category_code, default_unit_code)
				VALUES ('Test ingredient', 'GRAINS', 'G') RETURNING id
				""").query(Long.class).single();
		String name = "Test allergen " + UUID.randomUUID();
		var allergen = catalogs.create("allergens", name, List.of(ingredient));

		var row = catalogs.list("allergens").stream()
				.filter(item -> item.code().equals(allergen.code())).findFirst().orElseThrow();
		assertEquals("Test ingredient", row.examples());
		assertEquals(1, row.usageCount());
		assertNotNull(row.updatedAt());
		assertEquals(ingredient, catalogs.ingredients(allergen.code()).stream()
				.filter(item -> item.linked()).findFirst().orElseThrow().id());

		var previousUpdate = OffsetDateTime.parse("2000-01-01T00:00:00Z");
		jdbc.sql("UPDATE allergens SET updated_at = :date WHERE code = :code")
				.param("date", previousUpdate).param("code", allergen.code()).update();
		catalogs.update("allergens", allergen.code(), " " + name + " ", List.of(ingredient), null);
		assertEquals(previousUpdate.toInstant(), allergenUpdatedAt(allergen.code()).toInstant());

		catalogs.update("allergens", allergen.code(), name, List.of(), null);

		assertEquals(0, catalogs.ingredients(allergen.code()).stream().filter(item -> item.linked()).count());
		assertTrue(allergenUpdatedAt(allergen.code()).isAfter(previousUpdate));
	}

	private OffsetDateTime allergenUpdatedAt(String code) {
		return jdbc.sql("SELECT updated_at FROM allergens WHERE code = :code")
				.param("code", code).query(OffsetDateTime.class).single();
	}

	@Test
	void unusedRecipeTypeCanMoveToAnotherGroupWithTheSameCode() {
		var type = catalogs.create("meal-types", "Test meal " + UUID.randomUUID());
		String updatedName = "Test dish " + UUID.randomUUID();

		catalogs.update("meal-types", type.code(), updatedName, null, "dish-types");

		assertFalse(catalogs.list("meal-types").stream().anyMatch(item -> item.code().equals(type.code())));
		var moved = catalogs.list("dish-types").stream()
				.filter(item -> item.code().equals(type.code())).findFirst().orElseThrow();
		assertEquals(updatedName, moved.name());
	}

	@Test
	void preparationTypeCanBeCreatedAndListedInItsOwnCatalog() {
		var type = catalogs.create("preparation-types", "Test preparation " + UUID.randomUUID());

		var row = catalogs.list("preparation-types").stream()
				.filter(item -> item.code().equals(type.code())).findFirst().orElseThrow();
		assertEquals(type.name(), row.name());
		assertEquals(0, row.usageCount());
	}
}
