package com.dishly.controller;

import java.util.List;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.dishly.dto.MapArea;
import com.dishly.dto.PantryRecipes;
import com.dishly.dto.RecipeCard;
import com.dishly.dto.RecipeDetails;
import com.dishly.dto.RecipeMarker;
import com.dishly.service.RecipeService;

@RestController
@RequestMapping("/dishly/recipe")
public class RecipeController {

    private final RecipeService recipeService;

    public RecipeController(RecipeService recipeService) {
        this.recipeService = recipeService;
    }

    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<RecipeCard>> getAllRecipeCards() {
        return ResponseEntity.ok(recipeService.getAllCards());
    }

    @GetMapping(value = "/rated", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<RecipeCard>> getRecipeCardsSortedByRating() {
        return ResponseEntity.ok(recipeService.getAllCardsSortedByRating());
    }

	@GetMapping(value = "/map", produces = MediaType.APPLICATION_JSON_VALUE)
	public List<RecipeMarker> getMap(@RequestParam("source") RecipeMarker.Source source,
			@RequestParam(value = "country", required = false) String country,
			@RequestParam(value = "region", required = false) String region) {
		return recipeService.getMarkers(source, country, region);
	}

	@GetMapping(value = "/map/areas", produces = MediaType.APPLICATION_JSON_VALUE)
	public List<MapArea> getMapAreas() {
		return recipeService.getMapAreas();
	}

    @GetMapping(value = "/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<RecipeDetails> getRecipeDetails(@PathVariable("id") long id) {
        return ResponseEntity.of(recipeService.getRecipeDetails(id));
    }

    @GetMapping(value = "/from-my-ingredients", produces = MediaType.APPLICATION_JSON_VALUE)
    public PantryRecipes getPantryRecipes(@AuthenticationPrincipal Jwt jwt) {
        return recipeService.getPantryRecipes(Long.parseLong(jwt.getSubject()));
    }
}
