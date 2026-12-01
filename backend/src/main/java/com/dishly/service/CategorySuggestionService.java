package com.dishly.service;

import com.dishly.dto.CategorySuggestion;
import com.dishly.repository.CategorySuggestionRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@Service
public class CategorySuggestionService {
	private final CategorySuggestionRepository repository;
	private final AdminCatalogService catalogs;

	public CategorySuggestionService(CategorySuggestionRepository repository, AdminCatalogService catalogs) {
		this.repository = repository;
		this.catalogs = catalogs;
	}

	public List<CategorySuggestion> list() {
		return repository.list();
	}

	@Transactional
	public void approve(UUID id, String name) {
		var target = requirePending(id);
		var category = catalogs.create("ingredient-categories", name);
		repository.assignCategory(target.ingredientId(), category.code());
		repository.recordDecision(id, "ACCEPTED", category.name());
	}

	@Transactional
	public void reject(UUID id) {
		requirePending(id);
		repository.recordDecision(id, "REJECTED", null);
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
