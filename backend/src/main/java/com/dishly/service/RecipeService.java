package com.dishly.service;

import java.util.List;
import java.util.Optional;

import com.dishly.dto.MapArea;
import com.dishly.dto.PantryRecipes;
import com.dishly.dto.RecipeCard;
import com.dishly.dto.RecipeDetails;
import com.dishly.dto.RecipeMarker;

public interface RecipeService {

	List<MapArea> getMapAreas();

	List<RecipeMarker> getMarkers(RecipeMarker.Source source, String country, String region);

    /** Returns recipe cards, newest first. */
    List<RecipeCard> getAllCards();

    /** Returns recipe cards by descending average rating, with unrated recipes last. */
    List<RecipeCard> getAllCardsSortedByRating();

    /** Returns a recipe with its ingredients and steps, if it exists. */
    Optional<RecipeDetails> getRecipeDetails(long id);

    /** Returns the user's available ingredients and the recipes they can make with them. */
    PantryRecipes getPantryRecipes(long userId);
}
