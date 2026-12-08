package com.dishly.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.dishly.repository.CategorySuggestionRepository.IngredientOption;
import com.dishly.service.CategorySuggestionService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

@RestController
@RequestMapping("/api/users/me/category-suggestions")
public class CategorySuggestionSubmissionController {
	private final CategorySuggestionService service;

	public CategorySuggestionSubmissionController(CategorySuggestionService service) {
		this.service = service;
	}

	@GetMapping("/ingredients")
	public List<IngredientOption> ingredients() {
		return service.ingredients();
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public void submit(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody Submission request) {
		service.submit(Long.parseLong(jwt.getSubject()), request.ingredientId(), request.name(), request.explanation());
	}

	public record Submission(@NotNull @Positive Long ingredientId, @NotBlank @Size(max = 120) String name,
			String explanation) {}
}
