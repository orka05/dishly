package com.dishly.repository;

import java.util.Optional;
import java.util.List;

import com.dishly.dto.MapArea;
import com.dishly.dto.PantryRecipes;
import com.dishly.dto.RecipeCard;
import com.dishly.dto.RecipeMarker;
import com.dishly.dto.RecipeDetails.Ingredient;
import com.dishly.dto.RecipeDetails.Step;

public interface RecipeRepository {

	List<MapArea> findMapAreas();

	List<RecipeMarker> findMarkers(RecipeMarker.Source source, String country, String region);

    /** Returns recipe cards, newest first. */
    List<RecipeCard> getAllCards();

    /** Returns recipe cards by descending average rating, with unrated recipes last. */
    List<RecipeCard> getCardsSortedByRating();

    /** Finds a recipe card, author, and description by recipe ID. */
    Optional<RecipeSummary> findSummaryById(long id);

    /** Returns the ingredients for a recipe in position order. */
    List<Ingredient> findIngredientsByRecipeId(long id);

    /** Returns the preparation steps for a recipe in position order. */
    List<Step> findStepsByRecipeId(long id);

    record RecipeSummary(RecipeCard card, String description, String authorUsername, boolean authorProfileAvailable) {}

    /** Returns the ingredients available to the user. */
    List<PantryRecipes.Ingredient> findUserIngredients(long userId);

    /** Returns cards for non-empty recipes whose ingredients are all available to the user. */
    List<RecipeCard> findCardsByUserIngredients(long userId);
}
