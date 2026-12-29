package com.dishly.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record ShoppingList(long id, String name, Instant createdAt, LocalDate plannedDate,
        Instant reminderAt, boolean permanent, Instant archivedAt, List<Item> items) {

    public record Item(long id, long ingredientId, String name, String brand, BigDecimal quantity,
            String unitCode, boolean purchased) {}

    public record Input(@NotBlank @Size(max = 120) String name, LocalDate plannedDate,
            Instant reminderAt, boolean permanent) {}

    public record ItemInput(@NotNull @Positive Long ingredientId,
            @NotNull @Positive @Digits(integer = 9, fraction = 3) BigDecimal quantity,
            @NotBlank String unitCode) {}

    public record Purchase(@NotNull Boolean purchased) {}
}
