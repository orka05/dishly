package com.dishly.dto;

import com.dishly.model.Location;

public record LocationResponse(Long id, String label) {

	public static LocationResponse from(Location location) {
		return location == null ? null : new LocationResponse(location.getId(), location.getLabel());
	}
}