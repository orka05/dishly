package com.dishly.service.impl;

import com.dishly.dto.CatalogEntry;
import com.dishly.dto.CatalogIngredient;
import com.dishly.dto.CatalogItem;
import com.dishly.repository.AdminCatalogRepository;
import com.dishly.repository.AdminCatalogRepository.Catalog;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Set;
import com.dishly.service.AdminCatalogService;
import java.util.UUID;

@Service
public class AdminCatalogServiceImpl implements AdminCatalogService {
	private final AdminCatalogRepository repository;

	public AdminCatalogServiceImpl(AdminCatalogRepository repository) {
		this.repository = repository;
	}

	@Override
	public List<CatalogItem> list(String catalog) {
		return repository.list(resolveCatalog(catalog));
	}

	@Override
	public List<CatalogIngredient> ingredients(String allergenCode) {
		return repository.ingredients(allergenCode);
	}

	@Override
	public CatalogEntry create(String catalog, String name) {
		CatalogEntry entry = new CatalogEntry(UUID.randomUUID().toString(), validatedName(name));
		repository.insert(resolveCatalog(catalog), entry);
		return entry;
	}

	@Transactional
	@Override
	public CatalogEntry create(String catalog, String name, List<Long> ingredientIds) {
		var entry = create(catalog, name);
		updateIngredientLinks(resolveCatalog(catalog), entry.code(), ingredientIds);
		return entry;
	}

	@Transactional
	@Override
	public CatalogEntry update(String catalog, String code, String name, List<Long> ingredientIds, String targetCatalog) {
		var entry = new CatalogEntry(code, validatedName(name));
		var source = resolveCatalog(catalog);
		var target = targetCatalog == null ? source : resolveCatalog(targetCatalog);
		if (source == target) {
			updateInCatalog(source, entry, ingredientIds);
		} else {
			moveRecipeType(source, target, entry, ingredientIds);
		}
		return entry;
	}

	private void updateInCatalog(Catalog catalog, CatalogEntry entry, List<Long> ingredientIds) {
		String currentName = repository.lockName(catalog, entry.code())
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
		boolean ingredientsChanged = updateIngredientLinks(catalog, entry.code(), ingredientIds);
		if (ingredientsChanged || !currentName.equals(entry.name())) {
			repository.update(catalog, entry);
		}
	}

	private void moveRecipeType(Catalog source, Catalog target, CatalogEntry entry, List<Long> ingredientIds) {
		if (!isRecipeType(source) || !isRecipeType(target) || ingredientIds != null) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
		}
		// Foreign keys prevent moving a type that a recipe or step still uses.
		requireEntry(repository.delete(source, entry.code()));
		repository.insert(target, entry);
	}

	private static boolean isRecipeType(Catalog catalog) {
		return switch (catalog) {
			case MEAL_TYPES, DISH_TYPES, DIET_TYPES, PREPARATION_TYPES -> true;
			default -> false;
		};
	}

	private boolean updateIngredientLinks(Catalog catalog, String code, List<Long> ingredientIds) {
		if (ingredientIds == null) return false;
		if (catalog != Catalog.ALLERGENS || ingredientIds.stream().anyMatch(id -> id == null || id <= 0)) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
		}
		var ids = Set.copyOf(ingredientIds);
		if (ids.equals(repository.linkedIngredientIds(code))) {
			return false;
		}
		if (repository.replaceAllergenIngredients(code, ids) != ids.size()) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown ingredient");
		}
		return true;
	}

	@Override
	public void delete(String catalog, String code) {
		requireEntry(repository.delete(resolveCatalog(catalog), code));
	}

	private static Catalog resolveCatalog(String catalog) {
		return switch (catalog) {
			case "meal-types" -> Catalog.MEAL_TYPES;
			case "dish-types" -> Catalog.DISH_TYPES;
			case "diet-types" -> Catalog.DIET_TYPES;
			case "preparation-types" -> Catalog.PREPARATION_TYPES;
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
