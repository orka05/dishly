package com.dishly.repository;

import java.util.List;
import java.util.Optional;

import com.dishly.dto.UserIngredient;
import com.dishly.dto.UserIngredient.Input;

public interface UserIngredientRepository {

    /** Lists the user's pantry items whose name contains the given text, sorted by name. */
    List<UserIngredient> findAll(long userId, String name);

    boolean containsIngredient(long ingredientId);

    boolean containsUnit(String unitCode);

    List<MeasurementUnit> findUnits();

    UserIngredient insert(long userId, Input input);

    /** Updates the user's item, which may also be changed to another ingredient. */
    Optional<UserIngredient> update(long userId, long previousIngredientId, Input input);

    boolean delete(long userId, long ingredientId);

    record MeasurementUnit(String code, String name) {}
}
