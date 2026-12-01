package com.dishly.repository;

import java.util.List;
import com.dishly.dto.RecipeCard;

public interface ProfileRecipeRepository {

	/** Returns cards for recipes written by the specified author, newest first. */
	List<RecipeCard> findByAuthor(long authorId);

	/** Returns the user's favorite recipe cards, most recently saved first. */
	List<RecipeCard> findFavorites(long userId);

	/** Deletes the recipe if it belongs to the author and reports whether it was deleted. */
	boolean deleteOwnRecipe(long recipeId, long authorId);
}
