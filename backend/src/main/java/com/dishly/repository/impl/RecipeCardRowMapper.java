package com.dishly.repository.impl;

import java.time.OffsetDateTime;

import org.springframework.jdbc.core.RowMapper;

import com.dishly.dto.RecipeCard;

final class RecipeCardRowMapper {
    static final RowMapper<RecipeCard> INSTANCE = (row, index) -> new RecipeCard(
            row.getLong("id"),
            row.getLong("author_id"),
            row.getString("title"),
            row.getString("cover_image_path"),
            row.getInt("total_minutes"),
            row.getInt("servings"),
            row.getBigDecimal("average_rating"),
            row.getLong("rating_count"),
            row.getObject("created_at", OffsetDateTime.class));

    private RecipeCardRowMapper() {}
}
