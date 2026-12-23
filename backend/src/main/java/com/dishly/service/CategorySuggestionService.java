package com.dishly.service;

import com.dishly.dto.CategorySuggestion;
import com.dishly.repository.CategorySuggestionRepository.IngredientOption;
import java.util.List;
import java.util.UUID;

public interface CategorySuggestionService {

	List<IngredientOption> ingredients();

	void submit(long userId, long ingredientId, String name, String explanation);

	/** Lists category suggestions, newest first. */
	List<CategorySuggestion> list();

	/** Approves a pending suggestion, creates the named category, and assigns it to the ingredient. */
	void approve(UUID id, String name);

	/** Rejects a pending suggestion without changing the ingredient's category. */
	void reject(UUID id);
}
