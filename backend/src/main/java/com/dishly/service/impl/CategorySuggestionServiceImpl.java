package com.dishly.service.impl;

import com.dishly.service.NotificationService;
import com.dishly.dto.CategorySuggestion;
import com.dishly.repository.CategorySuggestionRepository;
import com.dishly.repository.CategorySuggestionRepository.IngredientOption;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import com.dishly.service.AdminCatalogService;
import com.dishly.service.CategorySuggestionService;
import java.util.UUID;

@Service
public class CategorySuggestionServiceImpl implements CategorySuggestionService {
	private final CategorySuggestionRepository repository;
	private final AdminCatalogService catalogs;
	private final NotificationService notifications;

	public CategorySuggestionServiceImpl(CategorySuggestionRepository repository, AdminCatalogService catalogs,
			NotificationService notifications) {
		this.notifications = notifications;
		this.repository = repository;
		this.catalogs = catalogs;
	}

	@Override
	public List<IngredientOption> ingredients() {
		return repository.ingredients();
	}

	@Transactional
	@Override
	public void submit(long userId, long ingredientId, String name, String explanation) {
		String details = explanation == null || explanation.isBlank() ? null : explanation.strip();
		var id = repository.submit(userId, ingredientId, name.strip(), details)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ingredient not found."));
		notifications.notifyAdmins("CATEGORY_SUGGESTION", "New category suggestion: " + name.strip(),
				"/admin?suggestion=" + id);
	}

	@Override
	public List<CategorySuggestion> list() {
		return repository.list();
	}

	@Transactional
	@Override
	public void approve(UUID id, String name) {
		var target = requirePending(id);
		var category = catalogs.create("ingredient-categories", name);
		repository.assignCategory(target.ingredientId(), category.code());
		repository.recordDecision(id, "ACCEPTED", category.name());
		notifications.categoryDecision(id);
	}

	@Transactional
	@Override
	public void reject(UUID id) {
		requirePending(id);
		repository.recordDecision(id, "REJECTED", null);
		notifications.categoryDecision(id);
	}

	private CategorySuggestionRepository.ReviewTarget requirePending(UUID id) {
		var target = repository.lock(id)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
		if (!"PENDING".equals(target.status())) {
			throw new ResponseStatusException(HttpStatus.CONFLICT);
		}
		return target;
	}
}
