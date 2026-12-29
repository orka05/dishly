package com.dishly.service.impl;

import java.util.List;
import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.dishly.dto.MapArea;
import com.dishly.dto.PantryRecipes;
import com.dishly.dto.RecipeRequest;
import com.dishly.dto.RecipeCard;
import com.dishly.dto.RecipeDetails;
import com.dishly.dto.RecipeMarker;
import com.dishly.service.RecipeService;
import com.dishly.repository.RecipeRepository;

@Service
public class RecipeServiceImpl implements RecipeService {

    private final RecipeRepository recipeRepository;

    public RecipeServiceImpl(RecipeRepository recipeRepository) {
        this.recipeRepository = recipeRepository;
    }


	@Override
	public List<MapArea> getMapAreas() {
		return recipeRepository.findMapAreas();
	}

	@Override
	public List<RecipeMarker> getMarkers(RecipeMarker.Source source, String country, String region) {
		return recipeRepository.findMarkers(source, placeName(country), placeName(region));
	}

	private static String placeName(String value) {
		if (value == null) return null;
		String name = value.strip();
		if (name.length() > RecipeRequest.SHORT_TEXT || !PlaceName.isValid(name)) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter a valid country or region.");
		}
		return name;
	}

    // Returns list of DTO objects for recipe cards sorted by creation date descending
    @Override
    public List<RecipeCard> getAllCards() {
        return recipeRepository.getAllCards();
    }

    // Returns list of recipe cards objects sorted by average rating descending
    @Override
    public List<RecipeCard> getAllCardsSortedByRating() {
        return recipeRepository.getCardsSortedByRating();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<RecipeDetails> getRecipeDetails(long id) {
        return recipeRepository.findSummaryById(id).map(summary -> {
            RecipeCard card = summary.card();
            return new RecipeDetails(
                    card.id(),
                    card.authorId(),
                    card.title(),
                    summary.authorUsername(),
                    summary.authorProfileAvailable(),
                    summary.description(),
                    card.coverImagePath(),
                    card.totalMinutes(),
                    card.servings(),
                    card.averageRating(),
                    card.ratingCount(),
                    card.createdAt(),
                    recipeRepository.findIngredientsByRecipeId(id),
                    recipeRepository.findStepsByRecipeId(id)
            );
        });
    }

    @Override
    @Transactional(readOnly = true)
    public PantryRecipes getPantryRecipes(long userId) {
        return new PantryRecipes(
                recipeRepository.findUserIngredients(userId),
                recipeRepository.findCardsByUserIngredients(userId)
        );
    }
}
