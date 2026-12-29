package com.dishly.dto;

import java.math.BigDecimal;

public record RecipeMarker(long id, String title, String location, double latitude, double longitude,
		String coverImagePath, String authorUsername, String dishType, String origin, BigDecimal averageRating) {
	public enum Source {
		AUTHOR, ORIGIN
	}
}
