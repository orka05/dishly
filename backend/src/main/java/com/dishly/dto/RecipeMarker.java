package com.dishly.dto;

import java.math.BigDecimal;

public record RecipeMarker(long id, String title, String location, String country, String region,
		double latitude, double longitude,
		String coverImagePath, String authorUsername, String dishType, String origin, BigDecimal averageRating) {
	public enum Source {
		AUTHOR, ORIGIN
	}
}
