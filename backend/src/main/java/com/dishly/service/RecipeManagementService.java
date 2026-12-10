package com.dishly.service;

import java.util.List;

import org.springframework.web.multipart.MultipartFile;

import com.dishly.dto.CreateRecipeRequest;
import com.dishly.dto.RecipeCard;
import com.dishly.dto.RecipeFormOptions;

public interface RecipeManagementService {

	/** Prefix of stored media paths; like other recipe image paths, they are relative to {@code /api}. */
	String MEDIA_PATH_PREFIX = "/recipes/media/";

	int MAX_GALLERY_PHOTOS = 10;

	/** Returns the catalogs and ingredients the recipe form offers. */
	RecipeFormOptions getFormOptions();

	/** Saves a new recipe with its media for the given author and returns its card. */
	RecipeCard createRecipe(long authorId, CreateRecipeRequest request, RecipeFiles files);

	/** Deletes a recipe owned by the given author together with its uploaded media. */
	void deleteRecipe(long authorId, long recipeId);

	/** Uploaded files of a new recipe; step photos are ordered by step. */
	record RecipeFiles(MultipartFile cover, List<MultipartFile> gallery, List<MultipartFile> stepPhotos,
			MultipartFile video) {

		public RecipeFiles {
			gallery = gallery == null ? List.of() : gallery;
			stepPhotos = stepPhotos == null ? List.of() : stepPhotos;
		}
	}
}
