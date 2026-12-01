package com.dishly.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.dishly.dto.LocationResponse;
import com.dishly.service.ProfileService;

@RestController
@RequestMapping("/api/locations")
public class LocationController {

	private final ProfileService profileService;

	public LocationController(ProfileService profileService) {
		this.profileService = profileService;
	}

	@GetMapping
	public ResponseEntity<List<LocationResponse>> getLocations() {
		return ResponseEntity.ok(profileService.getLocations());
	}
}