package com.dishly.repository;

import com.dishly.dto.CatalogEntry;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class AdminCatalogRepository {
	private final JdbcClient jdbc;

	public AdminCatalogRepository(JdbcClient jdbc) {
		this.jdbc = jdbc;
	}

	public List<CatalogEntry> list(Catalog catalog) {
		return jdbc.sql("SELECT code, name FROM " + catalog.table)
				.query(CatalogEntry.class)
				.list();
	}

	public void insert(Catalog catalog, CatalogEntry entry) {
		jdbc.sql("INSERT INTO " + catalog.table + " (code, name) VALUES (:code, :name)")
				.param("code", entry.code())
				.param("name", entry.name())
				.update();
	}

	public int update(Catalog catalog, CatalogEntry entry) {
		return jdbc.sql("UPDATE " + catalog.table + " SET name = :name WHERE code = :code")
				.param("code", entry.code())
				.param("name", entry.name())
				.update();
	}

	public int delete(Catalog catalog, String code) {
		return jdbc.sql("DELETE FROM " + catalog.table + " WHERE code = :code")
				.param("code", code)
				.update();
	}

	public enum Catalog {
		MEAL_TYPES("meal_types"),
		DISH_TYPES("dish_types"),
		DIET_TYPES("diet_types"),
		INGREDIENT_CATEGORIES("ingredient_categories"),
		ALLERGENS("allergens");

		private final String table;

		Catalog(String table) {
			this.table = table;
		}
	}
}
