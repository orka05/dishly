package com.dishly.service;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

public interface OriginGeocoder {

	/**
	 * Finds the coordinates of a recipe origin. Only the geographic fields of a recipe are sent, never user or
	 * profile data.
	 */
	Point locate(String country, String region, String city);

	@JsonIgnoreProperties(ignoreUnknown = true)
	record Point(Double lat, Double lon) {}
}
