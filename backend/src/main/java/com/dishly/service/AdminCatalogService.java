package com.dishly.service;

import com.dishly.dto.CatalogEntry;
import com.dishly.repository.AdminCatalogRepository;
import com.dishly.repository.AdminCatalogRepository.Catalog;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@Service
public class AdminCatalogService {
	private final AdminCatalogRepository repository;

	public AdminCatalogService(AdminCatalogRepository repository) {
		this.repository = repository;
	}

	public List<CatalogEntry> list(String catalog) {
		return repository.list(resolveCatalog(catalog));
	}

	public CatalogEntry create(String catalog, String name) {
		CatalogEntry entry = new CatalogEntry(UUID.randomUUID().toString(), validatedName(name));
		repository.insert(resolveCatalog(catalog), entry);
		return entry;
	}

	public CatalogEntry update(String catalog, String code, String name) {
		CatalogEntry entry = new CatalogEntry(code, validatedName(name));
		requireEntry(repository.update(resolveCatalog(catalog), entry));
		return entry;
	}

	public void delete(String catalog, String code) {
		requireEntry(repository.delete(resolveCatalog(catalog), code));
	}

	private static Catalog resolveCatalog(String catalog) {
		return switch (catalog) {
			case "meal-types" -> Catalog.MEAL_TYPES;
			case "dish-types" -> Catalog.DISH_TYPES;
			case "diet-types" -> Catalog.DIET_TYPES;
			case "ingredient-categories" -> Catalog.INGREDIENT_CATEGORIES;
			case "allergens" -> Catalog.ALLERGENS;
			default -> throw new ResponseStatusException(HttpStatus.NOT_FOUND);
		};
	}

	private static String validatedName(String name) {
		String trimmed = name == null ? "" : name.strip();
		if (trimmed.isEmpty() || trimmed.length() > 120) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
		}
		return trimmed;
	}

	private static void requireEntry(int updated) {
		if (updated == 0) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND);
		}
	}
}
