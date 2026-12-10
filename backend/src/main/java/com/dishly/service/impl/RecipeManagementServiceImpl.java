package com.dishly.service.impl;

import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.server.ResponseStatusException;

import com.dishly.dto.CreateRecipeRequest;
import com.dishly.dto.RecipeCard;
import com.dishly.dto.RecipeFormOptions;
import com.dishly.repository.RecipeManagementRepository;
import com.dishly.repository.RecipeManagementRepository.Catalog;
import com.dishly.repository.RecipeManagementRepository.NewIngredient;
import com.dishly.repository.RecipeManagementRepository.NewRecipe;
import com.dishly.repository.RecipeManagementRepository.NewStep;
import com.dishly.repository.RecipeRepository;
import com.dishly.repository.RecipeRepository.RecipeSummary;
import com.dishly.service.RecipeManagementService;
import com.dishly.service.RecipeMediaStorage;

@Service
public class RecipeManagementServiceImpl implements RecipeManagementService {

	private static final Logger log = LoggerFactory.getLogger(RecipeManagementService.class);

	/** Preparation types whose duration may be left empty (same rule as the recipe_steps table). */
	private static final Set<String> OPTIONAL_DURATION_TYPES = Set.of("NO_HEAT", "OTHER");

	private final RecipeManagementRepository repository;
	private final RecipeRepository recipeRepository;
	private final RecipeMediaStorage mediaStorage;

	public RecipeManagementServiceImpl(RecipeManagementRepository repository, RecipeRepository recipeRepository,
			RecipeMediaStorage mediaStorage) {
		this.repository = repository;
		this.recipeRepository = recipeRepository;
		this.mediaStorage = mediaStorage;
	}

	@Transactional(readOnly = true)
	@Override
	public RecipeFormOptions getFormOptions() {
		return new RecipeFormOptions(
				repository.findCatalog(Catalog.MEAL_TYPES),
				repository.findCatalog(Catalog.DISH_TYPES),
				repository.findCatalog(Catalog.DIET_TYPES),
				repository.findCatalog(Catalog.PREPARATION_TYPES),
				repository.findCatalog(Catalog.MEASUREMENT_UNITS),
				repository.findIngredients());
	}

	@Transactional
	@Override
	public RecipeCard createRecipe(long authorId, CreateRecipeRequest request, RecipeFiles files) {
		validate(request, files);

		List<String> storedFiles = new ArrayList<>();
		deleteFilesAfter(TransactionSynchronization.STATUS_ROLLED_BACK, storedFiles);

		String coverPath = mediaPath(storedFiles, mediaStorage.saveImage(files.cover()));
		List<String> galleryPaths = files.gallery().stream()
				.map(photo -> mediaPath(storedFiles, mediaStorage.saveImage(photo)))
				.toList();
		String videoLocation = files.video() != null
				? mediaPath(storedFiles, mediaStorage.saveVideo(files.video()))
				: blankToNull(request.videoUrl());

		List<NewStep> steps = new ArrayList<>();
		int nextStepPhoto = 0;
		for (CreateRecipeRequest.Step step : request.steps()) {
			List<String> photoPaths = new ArrayList<>();
			for (int photo = 0; photo < step.photoCount(); photo++) {
				photoPaths.add(mediaPath(storedFiles, mediaStorage.saveImage(files.stepPhotos().get(nextStepPhoto++))));
			}
			steps.add(new NewStep(blankToNull(step.title()), step.instructions().strip(), step.preparationTypeCode(),
					step.durationMinutes(), photoPaths));
		}

		List<NewIngredient> ingredients = request.ingredients().stream()
				.map(ingredient -> new NewIngredient(ingredient.ingredientId(), ingredient.quantity(),
						ingredient.quantity() == null ? null : ingredient.unitCode(), blankToNull(ingredient.notes())))
				.toList();

		long recipeId = repository.insert(authorId, new NewRecipe(request.title().strip(), request.mealTypeCode(),
				request.dishTypeCode(), request.dietTypeCode(), request.servings(), request.totalMinutes(), coverPath,
				galleryPaths, videoLocation, blankToNull(request.story()), originLocation(request), ingredients,
				steps));
		return recipeRepository.findSummaryById(recipeId).map(RecipeSummary::card).orElseThrow();
	}

	@Transactional
	@Override
	public void deleteRecipe(long authorId, long recipeId) {
		List<String> fileNames = repository.deleteOwnRecipe(recipeId, authorId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Recipe not found."))
				.stream()
				.filter(path -> path.startsWith(MEDIA_PATH_PREFIX))
				.map(path -> path.substring(MEDIA_PATH_PREFIX.length()))
				.toList();
		deleteFilesAfter(TransactionSynchronization.STATUS_COMMITTED, fileNames);
	}

	/** Checks everything the database would reject, before any file is stored. */
	private void validate(CreateRecipeRequest request, RecipeFiles files) {
		requireKnown(Catalog.MEAL_TYPES, List.of(request.mealTypeCode()), "Unknown meal type.");
		requireKnown(Catalog.DISH_TYPES, List.of(request.dishTypeCode()), "Unknown dish type.");
		requireKnown(Catalog.DIET_TYPES, List.of(request.dietTypeCode()), "Unknown diet type.");

		var ingredients = request.ingredients();
		if (!repository.containsAllIngredients(ingredients.stream().map(CreateRecipeRequest.Ingredient::ingredientId)
				.toList())) {
			throw badRequest("Unknown ingredient.");
		}
		if (ingredients.stream().anyMatch(ingredient -> ingredient.quantity() != null
				&& (ingredient.unitCode() == null || ingredient.unitCode().isBlank()))) {
			throw badRequest("Choose a unit for every ingredient amount.");
		}
		requireKnown(Catalog.MEASUREMENT_UNITS, ingredients.stream()
				.filter(ingredient -> ingredient.quantity() != null)
				.map(CreateRecipeRequest.Ingredient::unitCode)
				.toList(), "Unknown measurement unit.");

		var steps = request.steps();
		requireKnown(Catalog.PREPARATION_TYPES,
				steps.stream().map(CreateRecipeRequest.Step::preparationTypeCode).toList(),
				"Unknown preparation type.");
		for (int index = 0; index < steps.size(); index++) {
			var step = steps.get(index);
			if (step.durationMinutes() == null && !OPTIONAL_DURATION_TYPES.contains(step.preparationTypeCode())) {
				throw badRequest("Step " + (index + 1) + " needs a duration.");
			}
		}

		if (steps.stream().mapToInt(CreateRecipeRequest.Step::photoCount).sum() != files.stepPhotos().size()) {
			throw badRequest("The step photos do not match the steps.");
		}
		if (files.gallery().size() > MAX_GALLERY_PHOTOS) {
			throw badRequest("Add at most " + MAX_GALLERY_PHOTOS + " photos.");
		}
		if (files.video() != null && request.videoUrl() != null) {
			throw badRequest("Choose either a video file or a video link.");
		}
	}

	private void requireKnown(Catalog catalog, List<String> codes, String message) {
		if (!repository.containsAll(catalog, codes)) {
			throw badRequest(message);
		}
	}

	private Long originLocation(CreateRecipeRequest request) {
		String country = blankToNull(request.country());
		String region = blankToNull(request.region());
		String city = blankToNull(request.city());
		if (country == null && region == null && city == null) {
			return null;
		}
		return repository.findOrCreateLocation(country, region, city);
	}

	private static String mediaPath(List<String> storedFiles, String fileName) {
		storedFiles.add(fileName);
		return MEDIA_PATH_PREFIX + fileName;
	}

	/** Files are not part of the database transaction, so they are removed once its outcome is known. */
	private void deleteFilesAfter(int transactionStatus, List<String> fileNames) {
		TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
			@Override
			public void afterCompletion(int status) {
				if (status == transactionStatus) {
					fileNames.forEach(RecipeManagementServiceImpl.this::deleteFile);
				}
			}
		});
	}

	private void deleteFile(String fileName) {
		try {
			mediaStorage.delete(fileName);
		} catch (UncheckedIOException ex) {
			log.warn("Could not clean up recipe media {}", fileName, ex);
		}
	}

	private static String blankToNull(String value) {
		return value == null || value.isBlank() ? null : value.strip();
	}

	private static ResponseStatusException badRequest(String message) {
		return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
	}
}
