package com.dishly.repository.impl;

import com.dishly.dto.CatalogEntry;
import com.dishly.dto.CatalogIngredient;
import com.dishly.dto.CatalogItem;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.sql.Types;
import java.util.List;
import java.util.Optional;
import com.dishly.repository.AdminCatalogRepository;
import java.util.Set;

@Repository
public class AdminCatalogRepositoryImpl implements AdminCatalogRepository {
	private final JdbcClient jdbc;

	public AdminCatalogRepositoryImpl(JdbcClient jdbc) {
		this.jdbc = jdbc;
	}

	@Override
	public List<CatalogItem> list(Catalog catalog) {
		SqlCatalog sqlCatalog = SqlCatalog.valueOf(catalog.name());
		return jdbc.sql("""
				SELECT c.code, c.name, c.updated_at, stats.usage_count, stats.examples
				FROM %s c
				CROSS JOIN LATERAL (%s) stats
				""".formatted(sqlCatalog.table, sqlCatalog.stats))
				.query(CatalogItem.class)
				.list();
	}

	@Override
	public List<CatalogIngredient> ingredients(String allergenCode) {
		return jdbc.sql("""
				SELECT i.id, concat_ws(' · ', i.name, i.brand) AS name,
				       EXISTS (SELECT 1 FROM ingredient_allergens ia
				               WHERE ia.ingredient_id = i.id AND ia.allergen_code = :code) AS linked
				FROM ingredients i
				ORDER BY lower(i.name), i.id
				""").param("code", allergenCode, Types.VARCHAR)
				.query(CatalogIngredient.class).list();
	}

	@Override
	public Set<Long> linkedIngredientIds(String code) {
		return jdbc.sql("SELECT ingredient_id FROM ingredient_allergens WHERE allergen_code = :code")
				.param("code", code).query(Long.class).set();
	}

	@Override
	public int replaceAllergenIngredients(String code, Set<Long> ids) {
		jdbc.sql("DELETE FROM ingredient_allergens WHERE allergen_code = :code")
				.param("code", code).update();
		if (ids.isEmpty()) {
			return 0;
		}
		return jdbc.sql("""
					INSERT INTO ingredient_allergens (ingredient_id, allergen_code)
					SELECT id, :code FROM ingredients WHERE id IN (:ids)
					""").param("code", code).param("ids", ids).update();
	}

	@Override
	public void insert(Catalog catalog, CatalogEntry entry) {
		jdbc.sql("INSERT INTO " + SqlCatalog.valueOf(catalog.name()).table + " (code, name, updated_at) VALUES (:code, :name, now())")
				.param("code", entry.code())
				.param("name", entry.name())
				.update();
	}

	@Override
	public int update(Catalog catalog, CatalogEntry entry) {
		return jdbc.sql("UPDATE " + SqlCatalog.valueOf(catalog.name()).table + " SET name = :name, updated_at = now() WHERE code = :code")
				.param("code", entry.code())
				.param("name", entry.name())
				.update();
	}

	@Override
	public Optional<String> lockName(Catalog catalog, String code) {
		return jdbc.sql("SELECT name FROM " + SqlCatalog.valueOf(catalog.name()).table + " WHERE code = :code FOR UPDATE")
				.param("code", code).query(String.class).optional();
	}

	@Override
	public int delete(Catalog catalog, String code) {
		return jdbc.sql("DELETE FROM " + SqlCatalog.valueOf(catalog.name()).table + " WHERE code = :code")
				.param("code", code)
				.update();
	}

	private enum SqlCatalog {
		MEAL_TYPES("meal_types", recipeStats("meal_type_code")),
		DISH_TYPES("dish_types", recipeStats("dish_type_code")),
		DIET_TYPES("diet_types", recipeStats("diet_type_code")),
		PREPARATION_TYPES("preparation_types", """
				SELECT count(DISTINCT recipe_id) AS usage_count, NULL::text AS examples
				FROM recipe_steps WHERE preparation_type_code = c.code
				"""),
		INGREDIENT_CATEGORIES("ingredient_categories", ingredientStats(
				"FROM ingredients i WHERE i.category_code = c.code")),
		ALLERGENS("allergens", ingredientStats("""
				FROM ingredient_allergens ia JOIN ingredients i ON i.id = ia.ingredient_id
				WHERE ia.allergen_code = c.code
				"""));

		private final String table;
		private final String stats;

		SqlCatalog(String table, String stats) {
			this.table = table;
			this.stats = stats;
		}

		private static String recipeStats(String column) {
			return "SELECT count(*) AS usage_count, NULL::text AS examples FROM recipes WHERE " + column + " = c.code";
		}

		private static String ingredientStats(String source) {
			return """
					SELECT count(*) AS usage_count,
					       array_to_string((array_agg(DISTINCT i.name ORDER BY i.name))[1:3], ', ') AS examples
					""" + source;
		}
	}
}
