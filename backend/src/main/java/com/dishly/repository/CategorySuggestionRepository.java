package com.dishly.repository;

import com.dishly.dto.CategorySuggestion;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CategorySuggestionRepository {

	List<IngredientOption> ingredients();

	Optional<UUID> submit(long userId, long ingredientId, String name, String explanation);

	/** Lists category suggestions with their ingredient and author details, newest first. */
	List<CategorySuggestion> list();

	/** Locks a suggestion and returns the ingredient and current review status. */
	Optional<ReviewTarget> lock(UUID id);

	/** Assigns the specified category to the ingredient. */
	void assignCategory(long ingredientId, String categoryCode);

	/** Stores the review outcome and the approved category name, if applicable. */
	void recordDecision(UUID id, String status, String approvedName);

	record ReviewTarget(long ingredientId, String status) {}

	record IngredientOption(long id, String name, String brand, String category) {}
}
