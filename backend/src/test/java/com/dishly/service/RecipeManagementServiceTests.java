package com.dishly.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.dishly.dto.RecipeRequest;
import com.dishly.dto.RecipeRequest.Ingredient;
import com.dishly.dto.RecipeRequest.Step;
import com.dishly.dto.RecipeCard;
import com.dishly.service.RecipeManagementService.RecipeFiles;

@SpringBootTest
@Transactional
class RecipeManagementServiceTests {

	@TempDir
	static Path mediaDirectory;

	@DynamicPropertySource
	static void storeMediaInTemporaryDirectory(DynamicPropertyRegistry registry) {
		registry.add("app.recipe-media-dir", () -> mediaDirectory.toString());
	}

	@Autowired
	private RecipeManagementService recipes;

	@Autowired
	private JdbcClient jdbc;

	@MockitoBean
	private OriginGeocoder geocoder;

	@BeforeEach
	void stubGeocoding() {
		when(geocoder.locate(null, null, "Test town")).thenReturn(new OriginGeocoder.Point(32.1, 19.5));
	}

	@Test
	void savesRecipeWithIngredientsStepsPhotosAndOrigin() throws IOException {
		long authorId = createUser();
		long flour = createIngredient();
		long salt = createIngredient();
		var request = request(
				List.of(new Ingredient(flour, new BigDecimal("250"), unit(), " sifted "),
						new Ingredient(salt, null, unit(), " ")),
				List.of(new Step("Mix", "Mix everything.", "NO_HEAT", null, 1, null),
						new Step(" ", "Bake it.", "BAKE", 25, 0, null)));

		RecipeCard card = recipes.createRecipe(authorId, request,
				new RecipeFiles(image(), List.of(image()), List.of(image()), null));

		assertThat(card.title()).isEqualTo("Test pancakes");
		assertThat(card.coverImagePath()).startsWith(RecipeManagementService.MEDIA_PATH_PREFIX);
		assertThat(storedFiles()).hasSize(3);
		assertThat(jdbc.sql("""
				SELECT ingredient_id, quantity, unit_code, notes FROM recipe_ingredients
				WHERE recipe_id = :recipe ORDER BY position
				""").param("recipe", card.id()).query().listOfRows())
				.extracting(row -> List.of(row.get("ingredient_id"), String.valueOf(row.get("quantity")),
						String.valueOf(row.get("unit_code")), String.valueOf(row.get("notes"))))
				.containsExactly(List.of(flour, "250.000", unit(), "sifted"), List.of(salt, "null", "null", "null"));
		assertThat(jdbc.sql("""
				SELECT coalesce(title, '-') || ':' || (SELECT count(*) FROM recipe_step_images image
				    WHERE image.recipe_id = step.recipe_id AND image.step_position = step.position)
				FROM recipe_steps step WHERE recipe_id = :recipe ORDER BY position
				""").param("recipe", card.id()).query(String.class).list()).containsExactly("Mix:1", "-:0");
		assertThat(jdbc.sql("SELECT count(*) FROM recipe_images WHERE recipe_id = :recipe")
				.param("recipe", card.id()).query(Long.class).single()).isEqualTo(1);
		assertThat(jdbc.sql("""
				SELECT location.city FROM recipes recipe JOIN locations location ON location.id = recipe.origin_location_id
				WHERE recipe.id = :recipe
				""").param("recipe", card.id()).query(String.class).single()).isEqualTo("Test town");
	}

	@Test
	void cookedStepsNeedADurationAndNothingIsStoredWhenRejected() throws IOException {
		long authorId = createUser();
		var request = request(List.of(new Ingredient(createIngredient(), null, null, null)),
				List.of(new Step(null, "Bake it.", "BAKE", null, 0, null)));

		assertBadRequest(() -> recipes.createRecipe(authorId, request, new RecipeFiles(image(), null, null, null)));
		assertThat(storedFiles()).isEmpty();
	}

	@Test
	void unknownIngredientIsRejected() {
		long authorId = createUser();
		var request = request(List.of(new Ingredient(-1L, null, null, null)),
				List.of(new Step(null, "Serve.", "NO_HEAT", null, 0, null)));

		assertBadRequest(() -> recipes.createRecipe(authorId, request, new RecipeFiles(image(), null, null, null)));
	}

	@Test
	void knownCityIsReusedWhenTheRegionIsLeftOut() {
		long knownTown = jdbc.sql("""
				INSERT INTO locations (region, city, latitude, longitude)
				VALUES ('Test region', 'Test town', 1, 1)
				RETURNING id
				""").query(Long.class).single();
		var request = request(List.of(new Ingredient(createIngredient(), null, null, null)),
				List.of(new Step(null, "Serve.", "NO_HEAT", null, 0, null)));

		long recipeId = recipes.createRecipe(createUser(), request, new RecipeFiles(image(), null, null, null)).id();

		assertThat(jdbc.sql("SELECT origin_location_id FROM recipes WHERE id = :recipe").param("recipe", recipeId)
				.query(Long.class).single()).isEqualTo(knownTown);
	}

	@Test
	void editingReplacesTheRecipeAndKeepsTheListedMedia() {
		long authorId = createUser();
		var original = request(List.of(new Ingredient(createIngredient(), null, null, null)),
				List.of(new Step("Mix", "Mix everything.", "NO_HEAT", null, 1, null)));
		long recipeId = recipes.createRecipe(authorId, original,
				new RecipeFiles(image(), List.of(image()), List.of(image()), null)).id();
		RecipeRequest editable = recipes.getEditableRecipe(authorId, recipeId);
		assertThat(editable.existingGallery()).hasSize(1);
		assertThat(editable.steps().getFirst().existingPhotos()).hasSize(1);

		long newIngredient = createIngredient();
		var edited = new RecipeRequest("Edited title", editable.mealTypeCode(), editable.dishTypeCode(),
				editable.dietTypeCode(), 2, 15, List.of(new Ingredient(newIngredient, null, null, null)),
				List.of(new Step(null, "Serve.", "NO_HEAT", null, 0, editable.steps().getFirst().existingPhotos()),
						new Step(null, "Bake it.", "BAKE", 20, 0, null)),
				null, null, null, null, null, editable.existingCover(), List.of(), null);

		RecipeCard card = recipes.updateRecipe(authorId, recipeId, edited, new RecipeFiles(null, null, null, null));

		assertThat(card.title()).isEqualTo("Edited title");
		assertThat(card.coverImagePath()).isEqualTo(editable.existingCover());
		RecipeRequest saved = recipes.getEditableRecipe(authorId, recipeId);
		assertThat(saved.ingredients()).extracting(Ingredient::ingredientId).containsExactly(newIngredient);
		assertThat(saved.steps()).extracting(Step::instructions).containsExactly("Serve.", "Bake it.");
		assertThat(saved.steps().getFirst().existingPhotos()).isEqualTo(editable.steps().getFirst().existingPhotos());
		assertThat(saved.existingGallery()).isEmpty();
		assertThat(saved.city()).isNull();
	}

	@Test
	void onlyTheAuthorCanEditARecipeAndOnlyWithItsOwnMedia() {
		long authorId = createUser();
		var request = request(List.of(new Ingredient(createIngredient(), null, null, null)),
				List.of(new Step(null, "Serve.", "NO_HEAT", null, 0, null)));
		long recipeId = recipes.createRecipe(authorId, request, new RecipeFiles(image(), null, null, null)).id();
		long otherRecipeId = recipes.createRecipe(authorId, request, new RecipeFiles(image(), null, null, null)).id();
		String otherCover = recipes.getEditableRecipe(authorId, otherRecipeId).existingCover();
		var withOtherCover = new RecipeRequest("Title", request.mealTypeCode(), request.dishTypeCode(),
				request.dietTypeCode(), 1, 10, request.ingredients(), request.steps(), null, null, null, null, null,
				otherCover, null, null);

		assertThatThrownBy(() -> recipes.updateRecipe(createUser(), recipeId, withOtherCover,
				new RecipeFiles(image(), null, null, null)))
				.isInstanceOfSatisfying(ResponseStatusException.class,
						error -> assertThat(error.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
		assertBadRequest(() -> recipes.updateRecipe(authorId, recipeId, withOtherCover,
				new RecipeFiles(null, null, null, null)));
	}

	@Test
	void onlyTheAuthorCanDeleteARecipe() {
		long authorId = createUser();
		long otherUserId = createUser();
		var request = request(List.of(new Ingredient(createIngredient(), null, null, null)),
				List.of(new Step(null, "Serve.", "NO_HEAT", null, 0, null)));
		long recipeId = recipes.createRecipe(authorId, request, new RecipeFiles(image(), null, null, null)).id();

		assertThatThrownBy(() -> recipes.deleteRecipe(otherUserId, recipeId))
				.isInstanceOfSatisfying(ResponseStatusException.class,
						error -> assertThat(error.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));

		recipes.deleteRecipe(authorId, recipeId);
		assertThat(jdbc.sql("SELECT count(*) FROM recipes WHERE id = :recipe").param("recipe", recipeId)
				.query(Long.class).single()).isZero();
	}

	@Test
	void formOptionsListIngredientAllergens() {
		long ingredientId = createIngredient();
		String allergen = "Test allergen " + UUID.randomUUID();
		jdbc.sql("INSERT INTO allergens (code, name) VALUES (:name, :name)").param("name", allergen).update();
		jdbc.sql("INSERT INTO ingredient_allergens (ingredient_id, allergen_code) VALUES (:ingredient, :allergen)")
				.param("ingredient", ingredientId).param("allergen", allergen).update();

		var options = recipes.getFormOptions();

		assertThat(options.preparationTypes()).extracting("code").contains("NO_HEAT", "BAKE");
		assertThat(options.ingredients()).filteredOn(ingredient -> ingredient.id() == ingredientId)
				.singleElement().satisfies(ingredient -> assertThat(ingredient.allergens()).containsExactly(allergen));
	}

	private RecipeRequest request(List<Ingredient> ingredients, List<Step> steps) {
		return new RecipeRequest(" Test pancakes ", catalogCode("meal_types"), catalogCode("dish_types"),
				catalogCode("diet_types"), 4, 30, ingredients, steps, null, null, null, " Test town ", null, null,
				null, null);
	}

	private String unit() {
		return catalogCode("measurement_units");
	}

	private String catalogCode(String table) {
		return jdbc.sql("SELECT min(code) FROM " + table).query(String.class).single();
	}

	private static MockMultipartFile image() {
		return new MockMultipartFile("file", "photo.png", "image/png", new byte[] { 1, 2, 3 });
	}

	private static List<Path> storedFiles() throws IOException {
		try (Stream<Path> files = Files.list(mediaDirectory)) {
			return files.toList();
		}
	}

	private long createIngredient() {
		return jdbc.sql("""
				INSERT INTO ingredients (name, category_code, default_unit_code)
				VALUES (:name, (SELECT min(code) FROM ingredient_categories), (SELECT min(code) FROM measurement_units))
				RETURNING id
				""").param("name", "Test ingredient " + UUID.randomUUID()).query(Long.class).single();
	}

	private long createUser() {
		var username = "recipe-test-" + UUID.randomUUID();
		return jdbc.sql("""
				INSERT INTO app_users (username, email, password_hash, activated_at)
				VALUES (:username, :email, 'test-hash', now())
				RETURNING id
				""").param("username", username).param("email", username + "@example.test")
				.query(Long.class).single();
	}

	private static void assertBadRequest(ThrowingCallable call) {
		assertThatThrownBy(call).isInstanceOfSatisfying(ResponseStatusException.class,
				error -> assertThat(error.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST));
	}
}
