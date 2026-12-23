package com.dishly.service.impl;

import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import com.dishly.dto.RecipeCard;
import com.dishly.dto.RecipeFormOptions;
import com.dishly.dto.RecipeRequest;
import com.dishly.repository.RecipeManagementRepository;
import com.dishly.repository.RecipeManagementRepository.Catalog;
import com.dishly.repository.RecipeManagementRepository.NewIngredient;
import com.dishly.repository.RecipeManagementRepository.NewRecipe;
import com.dishly.repository.RecipeManagementRepository.NewStep;
import com.dishly.repository.RecipeRepository;
import com.dishly.repository.RecipeRepository.RecipeSummary;
import com.dishly.service.RecipeManagementService;
import com.dishly.service.RecipeMediaStorage;
import com.dishly.service.OriginGeocoder;

@Service
public class RecipeManagementServiceImpl implements RecipeManagementService {

	private static final Logger log = LoggerFactory.getLogger(RecipeManagementService.class);

	/** Preparation types whose duration may be left empty (same rule as the recipe_steps table). */
	private static final Set<String> OPTIONAL_DURATION_TYPES = Set.of("NO_HEAT", "OTHER");

	private final RecipeManagementRepository repository;
	private final RecipeRepository recipeRepository;
	private final RecipeMediaStorage mediaStorage;
	private final OriginGeocoder geocoder;

	public RecipeManagementServiceImpl(RecipeManagementRepository repository, RecipeRepository recipeRepository,
			RecipeMediaStorage mediaStorage, OriginGeocoder geocoder) {
		this.repository = repository;
		this.recipeRepository = recipeRepository;
		this.mediaStorage = mediaStorage;
		this.geocoder = geocoder;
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
	public RecipeCard createRecipe(long authorId, RecipeRequest request, RecipeFiles files) {
		validate(request, files, Set.of());
		long recipeId = repository.insert(authorId, toNewRecipe(request, files));
		return card(recipeId);
	}

	@Transactional(readOnly = true)
	@Override
	public RecipeRequest getEditableRecipe(long authorId, long recipeId) {
		RecipeRequest recipe = repository.findEditable(recipeId, authorId).orElseThrow(this::notFound);
		String video = recipe.existingVideo();
		if (video == null || video.startsWith(MEDIA_PATH_PREFIX)) {
			return recipe;
		}
		// The video is a link, not an uploaded file.
		return new RecipeRequest(recipe.title(), recipe.mealTypeCode(), recipe.dishTypeCode(), recipe.dietTypeCode(),
				recipe.servings(), recipe.totalMinutes(), recipe.ingredients(), recipe.steps(), video,
				recipe.country(), recipe.region(), recipe.city(), recipe.story(), recipe.existingCover(),
				recipe.existingGallery(), null);
	}

	@Transactional
	@Override
	public RecipeCard updateRecipe(long authorId, long recipeId, RecipeRequest request, RecipeFiles files) {
		Set<String> currentMedia = repository.lockMedia(recipeId, authorId).orElseThrow(this::notFound);
		validate(request, files, currentMedia);

		NewRecipe recipe = toNewRecipe(request, files);
		repository.update(recipeId, recipe);

		Set<String> keptMedia = mediaPaths(recipe);
		deleteFilesAfter(TransactionSynchronization.STATUS_COMMITTED, storedFileNames(
				currentMedia.stream().filter(path -> !keptMedia.contains(path)).toList()));
		return card(recipeId);
	}

	@Transactional
	@Override
	public void deleteRecipe(long authorId, long recipeId) {
		List<String> paths = repository.deleteOwnRecipe(recipeId, authorId).orElseThrow(this::notFound);
		deleteFilesAfter(TransactionSynchronization.STATUS_COMMITTED, storedFileNames(paths));
	}

	/**
	 * Checks everything the database would reject, before any file is stored. Existing media must be among
	 * {@code currentMedia}, the media of the recipe being edited.
	 */
	private void validate(RecipeRequest request, RecipeFiles files, Set<String> currentMedia) {
		requireKnown(Catalog.MEAL_TYPES, List.of(request.mealTypeCode()), "Unknown meal type.");
		requireKnown(Catalog.DISH_TYPES, List.of(request.dishTypeCode()), "Unknown dish type.");
		requireKnown(Catalog.DIET_TYPES, List.of(request.dietTypeCode()), "Unknown diet type.");
		validateIngredients(request.ingredients());
		validateSteps(request.steps(), files.stepPhotos());
		validateMedia(request, files, currentMedia);
	}

	private void validateIngredients(List<RecipeRequest.Ingredient> ingredients) {
		if (!repository.containsAllIngredients(ingredients.stream().map(RecipeRequest.Ingredient::ingredientId)
				.toList())) {
			throw badRequest("Unknown ingredient.");
		}
		if (ingredients.stream().anyMatch(ingredient -> ingredient.quantity() != null
				&& (ingredient.unitCode() == null || ingredient.unitCode().isBlank()))) {
			throw badRequest("Choose a unit for every ingredient amount.");
		}
		requireKnown(Catalog.MEASUREMENT_UNITS, ingredients.stream()
				.filter(ingredient -> ingredient.quantity() != null)
				.map(RecipeRequest.Ingredient::unitCode)
				.toList(), "Unknown measurement unit.");
	}

	private void validateSteps(List<RecipeRequest.Step> steps, List<MultipartFile> stepPhotos) {
		requireKnown(Catalog.PREPARATION_TYPES,
				steps.stream().map(RecipeRequest.Step::preparationTypeCode).toList(),
				"Unknown preparation type.");
		for (int index = 0; index < steps.size(); index++) {
			var step = steps.get(index);
			if (step.durationMinutes() == null && !OPTIONAL_DURATION_TYPES.contains(step.preparationTypeCode())) {
				throw badRequest("Step " + (index + 1) + " needs a duration.");
			}
			if (step.existingPhotos().size() + step.photoCount() > RecipeRequest.MAX_STEP_PHOTOS) {
				throw badRequest("Add at most " + RecipeRequest.MAX_STEP_PHOTOS + " photos to step " + (index + 1)
						+ ".");
			}
		}
		if (steps.stream().mapToInt(RecipeRequest.Step::photoCount).sum() != stepPhotos.size()) {
			throw badRequest("The step photos do not match the steps.");
		}
	}

	private static void validateMedia(RecipeRequest request, RecipeFiles files, Set<String> currentMedia) {
		if ((files.cover() == null) == (request.existingCover() == null)) {
			throw badRequest("Add one cover photo.");
		}
		if (request.existingGallery().size() + files.gallery().size() > RecipeRequest.MAX_GALLERY_PHOTOS) {
			throw badRequest("Add at most " + RecipeRequest.MAX_GALLERY_PHOTOS + " photos.");
		}
		if (Stream.of(files.video(), request.videoUrl(), request.existingVideo()).filter(video -> video != null)
				.count() > 1) {
			throw badRequest("Choose either a video file or a video link.");
		}
		if (!currentMedia.containsAll(existingMedia(request))) {
			throw badRequest("Unknown recipe media.");
		}
	}

	private static List<String> existingMedia(RecipeRequest request) {
		List<String> paths = new ArrayList<>(request.existingGallery());
		request.steps().forEach(step -> paths.addAll(step.existingPhotos()));
		Stream.of(request.existingCover(), request.existingVideo()).filter(path -> path != null).forEach(paths::add);
		return paths;
	}

	private void requireKnown(Catalog catalog, List<String> codes, String message) {
		if (!repository.containsAll(catalog, codes)) {
			throw badRequest(message);
		}
	}

	/** Stores the new files, which are removed again if the transaction rolls back, and builds the recipe. */
	private NewRecipe toNewRecipe(RecipeRequest request, RecipeFiles files) {
		Long originId = originLocation(request);
		List<String> storedFiles = new ArrayList<>();
		deleteFilesAfter(TransactionSynchronization.STATUS_ROLLED_BACK, storedFiles);

		String coverPath = files.cover() != null
				? mediaPath(storedFiles, mediaStorage.saveImage(files.cover()))
				: request.existingCover();
		List<String> galleryPaths = new ArrayList<>(request.existingGallery());
		files.gallery().forEach(photo -> galleryPaths.add(mediaPath(storedFiles, mediaStorage.saveImage(photo))));
		String videoLocation = files.video() != null
				? mediaPath(storedFiles, mediaStorage.saveVideo(files.video()))
				: request.existingVideo() != null ? request.existingVideo() : blankToNull(request.videoUrl());

		List<NewIngredient> ingredients = request.ingredients().stream()
				.map(ingredient -> new NewIngredient(ingredient.ingredientId(), ingredient.quantity(),
						ingredient.quantity() == null ? null : ingredient.unitCode(), blankToNull(ingredient.notes())))
				.toList();
		List<NewStep> steps = toNewSteps(request.steps(), files.stepPhotos(), storedFiles);

		return new NewRecipe(request.title().strip(), request.mealTypeCode(), request.dishTypeCode(),
				request.dietTypeCode(), request.servings(), request.totalMinutes(), coverPath, galleryPaths,
				videoLocation, blankToNull(request.story()), originId, ingredients, steps);
	}

	/** Step photos arrive in step order, so each step takes its {@code photoCount} next files. */
	private List<NewStep> toNewSteps(List<RecipeRequest.Step> requestSteps, List<MultipartFile> stepPhotos,
			List<String> storedFiles) {
		var photos = stepPhotos.iterator();
		List<NewStep> steps = new ArrayList<>();
		for (RecipeRequest.Step step : requestSteps) {
			List<String> photoPaths = new ArrayList<>(step.existingPhotos());
			for (int photo = 0; photo < step.photoCount(); photo++) {
				photoPaths.add(mediaPath(storedFiles, mediaStorage.saveImage(photos.next())));
			}
			steps.add(new NewStep(blankToNull(step.title()), step.instructions().strip(), step.preparationTypeCode(),
					step.durationMinutes(), photoPaths));
		}
		return steps;
	}

	private static Set<String> mediaPaths(NewRecipe recipe) {
		Set<String> paths = new HashSet<>(recipe.imagePaths());
		recipe.steps().forEach(step -> paths.addAll(step.imagePaths()));
		paths.add(recipe.coverImagePath());
		if (recipe.videoLocation() != null) {
			paths.add(recipe.videoLocation());
		}
		return paths;
	}

	private Long originLocation(RecipeRequest request) {
		String country = blankToNull(request.country());
		String region = blankToNull(request.region());
		String city = blankToNull(request.city());
		if (country == null && region == null && city == null) {
			return null;
		}
		var existing = repository.findOrigin(country, region, city);
		if (existing.isPresent() && existing.get().mapped()) {
			return existing.get().id();
		}
		var point = geocoder.locate(country, region, city);
		if (existing.isEmpty()) {
			return repository.insertOrigin(country, region, city, point.lat(), point.lon());
		}
		// Older recipes may already reference a place entered before geocoding was available.
		long id = existing.get().id();
		repository.setCoordinates(id, point.lat(), point.lon());
		return id;
	}

	private RecipeCard card(long recipeId) {
		return recipeRepository.findSummaryById(recipeId).map(RecipeSummary::card).orElseThrow();
	}

	private static String mediaPath(List<String> storedFiles, String fileName) {
		storedFiles.add(fileName);
		return MEDIA_PATH_PREFIX + fileName;
	}

	/** Returns the names of uploaded files among the paths; seeded images and video links are not files. */
	private static List<String> storedFileNames(Collection<String> paths) {
		return paths.stream()
				.filter(path -> path.startsWith(MEDIA_PATH_PREFIX))
				.map(path -> path.substring(MEDIA_PATH_PREFIX.length()))
				.toList();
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

	private ResponseStatusException notFound() {
		return new ResponseStatusException(HttpStatus.NOT_FOUND, "Recipe not found.");
	}

	private static ResponseStatusException badRequest(String message) {
		return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
	}
}
