package com.dishly.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record UserIngredient(long ingredientId, String name, String catalogBrand, String brand,
        BigDecimal quantity, String unitCode, LocalDate expiresOn) {

    public record Input(@NotNull @Positive Long ingredientId, @Size(max = 120) String brand,
            @Positive @Digits(integer = 9, fraction = 3) BigDecimal quantity,
            @Size(max = 80) String unitCode, LocalDate expiresOn) {

        public Input {
            brand = trimToNull(brand);
            unitCode = trimToNull(unitCode);
        }

        private static String trimToNull(String value) {
            return value == null || value.isBlank() ? null : value.strip();
        }
    }
}
