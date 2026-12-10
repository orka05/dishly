package com.dishly.dto;

import java.math.BigDecimal;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/** Recipe data sent as the JSON part of the create request; files are sent as separate parts. */
public record CreateRecipeRequest(
		@NotBlank @Size(max = SHORT_TEXT) String title,
		@NotBlank String mealTypeCode,
		@NotBlank String dishTypeCode,
		@NotBlank String dietTypeCode,
		@NotNull @Min(1) @Max(MAX_SERVINGS) Integer servings,
		@NotNull @Min(1) @Max(MAX_MINUTES) Integer totalMinutes,
		@NotEmpty @Size(max = MAX_ITEMS) List<@Valid @NotNull Ingredient> ingredients,
		@NotEmpty @Size(max = MAX_ITEMS) List<@Valid @NotNull Step> steps,
		@Size(max = URL_TEXT) @Pattern(regexp = "https?://\\S+", message = "Enter a valid link.") String videoUrl,
		@Size(max = SHORT_TEXT) String country,
		@Size(max = SHORT_TEXT) String region,
		@Size(max = SHORT_TEXT) String city,
		@Size(max = LONG_TEXT) String story) {

	public static final int SHORT_TEXT = 99;
	public static final int LONG_TEXT = 3000;
	public static final int URL_TEXT = 500;
	public static final int MAX_SERVINGS = 99;
	public static final int MAX_MINUTES = 999;
	public static final int MAX_ITEMS = 50;
	public static final int MAX_STEP_PHOTOS = 5;

	/** Quantity and unit are optional so that ingredients like "salt to taste" need no amount. */
	public record Ingredient(
			@NotNull @Positive Long ingredientId,
			@Positive @Digits(integer = 9, fraction = 3) BigDecimal quantity,
			String unitCode,
			@Size(max = SHORT_TEXT) String notes) {}

	/** {@code photoCount} tells how many of the uploaded step photos belong to this step, in order. */
	public record Step(
			@Size(max = SHORT_TEXT) String title,
			@NotBlank @Size(max = LONG_TEXT) String instructions,
			@NotBlank String preparationTypeCode,
			@Min(1) @Max(MAX_MINUTES) Integer durationMinutes,
			@Min(0) @Max(MAX_STEP_PHOTOS) int photoCount) {}
}
