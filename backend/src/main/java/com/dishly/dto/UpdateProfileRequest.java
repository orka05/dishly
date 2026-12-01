package com.dishly.dto;

import jakarta.validation.constraints.Size;

/** The username cannot be changed, so only the bio and location are editable. */
public record UpdateProfileRequest(@Size(max = 300) String bio, Long locationId) {
}