package com.dishly.repository;

import java.util.List;
import com.dishly.dto.RecipeCard;

public interface ProfileRecipeRepository {

	/** Returns cards for recipes written by the specified author, newest first. */
	List<RecipeCard> findByAuthor(long authorId);

	/** Returns the user's favorite recipe cards, most recently saved first. */
	List<RecipeCard> findFavorites(long userId);

	/** Inserts a missing favorite and returns whether the recipe exists. */
	boolean saveFavorite(long userId, long recipeId);

	/** Deletes the favorite link for the given user and recipe, if it exists. */
	void deleteFavorite(long userId, long recipeId);

	/** Deletes the recipe if it belongs to the author and reports whether it was deleted. */
	boolean deleteOwnRecipe(long recipeId, long authorId);
}
