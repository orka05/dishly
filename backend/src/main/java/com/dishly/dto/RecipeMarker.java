package com.dishly.dto;

public record RecipeMarker(long id, String title, String location, double latitude, double longitude) {
	public enum Source {
		AUTHOR, ORIGIN
	}
}
