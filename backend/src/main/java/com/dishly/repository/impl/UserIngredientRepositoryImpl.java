package com.dishly.repository.impl;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import com.dishly.dto.UserIngredient;
import com.dishly.dto.UserIngredient.Input;
import com.dishly.repository.UserIngredientRepository;

@Repository
public class UserIngredientRepositoryImpl implements UserIngredientRepository {
    private static final String SELECT_INGREDIENT = """
            SELECT entry.ingredient_id, ingredient.name, ingredient.brand AS catalog_brand,
                   entry.brand, entry.quantity, entry.unit_code, entry.expires_on
            FROM %s entry
            JOIN ingredients ingredient ON ingredient.id = entry.ingredient_id
            """;

    private static final RowMapper<UserIngredient> ROW_MAPPER = (row, index) -> new UserIngredient(
            row.getLong("ingredient_id"), row.getString("name"), row.getString("catalog_brand"),
            row.getString("brand"), row.getBigDecimal("quantity"), row.getString("unit_code"),
            row.getObject("expires_on", LocalDate.class));

    private final JdbcTemplate jdbc;

    public UserIngredientRepositoryImpl(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<UserIngredient> findAll(long userId, String name) {
        return jdbc.query(SELECT_INGREDIENT.formatted("user_ingredients") + """
                WHERE entry.user_id = ?
                  AND strpos(lower(ingredient.name), lower(?)) > 0
                ORDER BY lower(ingredient.name), entry.ingredient_id
                """, ROW_MAPPER, userId, name);
    }

    @Override
    public boolean containsIngredient(long ingredientId) {
        return Boolean.TRUE.equals(jdbc.queryForObject(
                "SELECT EXISTS (SELECT 1 FROM ingredients WHERE id = ?)", Boolean.class, ingredientId));
    }

    @Override
    public boolean containsUnit(String unitCode) {
        return Boolean.TRUE.equals(jdbc.queryForObject(
                "SELECT EXISTS (SELECT 1 FROM measurement_units WHERE code = ?)", Boolean.class, unitCode));
    }

    @Override
    public List<MeasurementUnit> findUnits() {
        return jdbc.query("SELECT code, name FROM measurement_units ORDER BY name, code",
                (row, index) -> new MeasurementUnit(row.getString("code"), row.getString("name")));
    }

    @Override
    public UserIngredient insert(long userId, Input input) {
        return jdbc.queryForObject("""
                WITH changed AS (
                    INSERT INTO user_ingredients (user_id, ingredient_id, brand, quantity, unit_code, expires_on)
                    VALUES (?, ?, ?, ?, ?, ?)
                    RETURNING ingredient_id, brand, quantity, unit_code, expires_on
                )
                """ + SELECT_INGREDIENT.formatted("changed"), ROW_MAPPER,
                userId, input.ingredientId(), input.brand(), input.quantity(), input.unitCode(), input.expiresOn());
    }

    @Override
    public Optional<UserIngredient> update(long userId, long previousIngredientId, Input input) {
        return jdbc.query("""
                WITH changed AS (
                    UPDATE user_ingredients
                    SET ingredient_id = ?, brand = ?, quantity = ?, unit_code = ?, expires_on = ?
                    WHERE user_id = ? AND ingredient_id = ?
                    RETURNING ingredient_id, brand, quantity, unit_code, expires_on
                )
                """ + SELECT_INGREDIENT.formatted("changed"), ROW_MAPPER,
                input.ingredientId(), input.brand(), input.quantity(), input.unitCode(), input.expiresOn(),
                userId, previousIngredientId).stream().findFirst();
    }

    @Override
    public boolean delete(long userId, long ingredientId) {
        return jdbc.update("DELETE FROM user_ingredients WHERE user_id = ? AND ingredient_id = ?",
                userId, ingredientId) == 1;
    }
}
