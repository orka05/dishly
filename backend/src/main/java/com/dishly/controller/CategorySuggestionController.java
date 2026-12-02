package com.dishly.controller;

import com.dishly.dto.CategorySuggestion;
import com.dishly.service.CategorySuggestionService;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping(value = "/api/admin/catalogs/suggestions", headers = "X-Requested-With=XMLHttpRequest")
public class CategorySuggestionController {
	private final CategorySuggestionService service;

	public CategorySuggestionController(CategorySuggestionService service) {
		this.service = service;
	}

	@GetMapping
	public List<CategorySuggestion> list() {
		return service.list();
	}

	@PostMapping("/{id}/approve")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void approve(@PathVariable UUID id, @RequestBody AdminCatalogController.NameRequest request) {
		service.approve(id, request.name());
	}

	@PostMapping("/{id}/reject")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void reject(@PathVariable UUID id) {
		service.reject(id);
	}

	@ExceptionHandler(DataIntegrityViolationException.class)
	@ResponseStatus(HttpStatus.CONFLICT)
	void conflict() {}
}
