package com.dishly.dto;

import java.math.BigDecimal;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record RecipeShoppingRequest(
        @Positive Long listId,
        @Size(max = 120) String newListName,
        @NotNull @Positive @Max(RecipeRequest.MAX_SERVINGS) Integer servings,
        @NotEmpty @Size(max = RecipeRequest.MAX_ITEMS) List<@Valid @NotNull Selection> ingredients) {

    // Only ingredients without a recipe amount need a user-supplied shopping quantity and unit.
    public record Selection(
            @Positive int position,
            @Positive long ingredientId,
            @Positive @Digits(integer = 9, fraction = 3) BigDecimal quantity,
            String unitCode) {}
}
