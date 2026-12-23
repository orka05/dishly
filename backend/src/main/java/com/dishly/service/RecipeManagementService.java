package com.dishly.service;

import java.util.List;

import org.springframework.web.multipart.MultipartFile;

import com.dishly.dto.RecipeCard;
import com.dishly.dto.RecipeFormOptions;
import com.dishly.dto.RecipeRequest;

public interface RecipeManagementService {

	/** Prefix of stored media paths; like other recipe image paths, they are relative to {@code /api}. */
	String MEDIA_PATH_PREFIX = "/recipes/media/";

	/** Returns the catalogs and ingredients the recipe form offers. */
	RecipeFormOptions getFormOptions();

	/** Saves a new recipe with its media for the given author and returns its card. */
	RecipeCard createRecipe(long authorId, RecipeRequest request, RecipeFiles files);

	/** Returns the author's recipe as recipe form data. */
	RecipeRequest getEditableRecipe(long authorId, long recipeId);

	/** Replaces the author's recipe with the given data, keeping the listed existing media, and returns its card. */
	RecipeCard updateRecipe(long authorId, long recipeId, RecipeRequest request, RecipeFiles files);

	/** Deletes a recipe owned by the given author together with its uploaded media. */
	void deleteRecipe(long authorId, long recipeId);

	/** Newly uploaded files of a recipe; step photos are ordered by step. */
	record RecipeFiles(MultipartFile cover, List<MultipartFile> gallery, List<MultipartFile> stepPhotos,
			MultipartFile video) {

		public RecipeFiles {
			gallery = gallery == null ? List.of() : gallery;
			stepPhotos = stepPhotos == null ? List.of() : stepPhotos;
		}
	}
}
