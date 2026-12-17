package com.dishly.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.dishly.dto.RecipeCard;
import com.dishly.dto.RecipeFormOptions;
import com.dishly.dto.RecipeRequest;
import com.dishly.service.RecipeManagementService;
import com.dishly.service.RecipeManagementService.RecipeFiles;

import jakarta.validation.Valid;

/** Recipes the logged-in user creates, edits and deletes. */
@RestController
@RequestMapping("/api/users/me/recipes")
public class RecipeManagementController {

	private final RecipeManagementService recipeService;

	public RecipeManagementController(RecipeManagementService recipeService) {
		this.recipeService = recipeService;
	}

	@GetMapping("/form-options")
	public ResponseEntity<RecipeFormOptions> getFormOptions() {
		return ResponseEntity.ok(recipeService.getFormOptions());
	}

	@PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public ResponseEntity<RecipeCard> createRecipe(@AuthenticationPrincipal Jwt jwt,
			@Valid @RequestPart("recipe") RecipeRequest recipe,
			@RequestPart(value = "cover", required = false) MultipartFile cover,
			@RequestPart(value = "gallery", required = false) List<MultipartFile> gallery,
			@RequestPart(value = "stepPhotos", required = false) List<MultipartFile> stepPhotos,
			@RequestPart(value = "video", required = false) MultipartFile video) {
		RecipeCard created = recipeService.createRecipe(userId(jwt), recipe,
				new RecipeFiles(cover, gallery, stepPhotos, video));
		return ResponseEntity.status(HttpStatus.CREATED).body(created);
	}

	@GetMapping("/{recipeId}")
	public ResponseEntity<RecipeRequest> getRecipe(@AuthenticationPrincipal Jwt jwt, @PathVariable long recipeId) {
		return ResponseEntity.ok(recipeService.getEditableRecipe(userId(jwt), recipeId));
	}

	/** The whole recipe is sent and replaces the stored one, so this is a PUT rather than a PATCH. */
	@PutMapping(value = "/{recipeId}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public ResponseEntity<RecipeCard> updateRecipe(@AuthenticationPrincipal Jwt jwt, @PathVariable long recipeId,
			@Valid @RequestPart("recipe") RecipeRequest recipe,
			@RequestPart(value = "cover", required = false) MultipartFile cover,
			@RequestPart(value = "gallery", required = false) List<MultipartFile> gallery,
			@RequestPart(value = "stepPhotos", required = false) List<MultipartFile> stepPhotos,
			@RequestPart(value = "video", required = false) MultipartFile video) {
		return ResponseEntity.ok(recipeService.updateRecipe(userId(jwt), recipeId, recipe,
				new RecipeFiles(cover, gallery, stepPhotos, video)));
	}

	@DeleteMapping("/{recipeId}")
	public ResponseEntity<Void> deleteRecipe(@AuthenticationPrincipal Jwt jwt, @PathVariable long recipeId) {
		recipeService.deleteRecipe(userId(jwt), recipeId);
		return ResponseEntity.noContent().build();
	}

	private static long userId(Jwt jwt) {
		return Long.parseLong(jwt.getSubject());
	}
}
