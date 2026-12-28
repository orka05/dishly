package com.dishly.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Mirrors the client-side validators in the Angular sign-up form. */
public record RegisterRequest(
		@NotBlank
		@Size(min = 3, max = 30)
		@Pattern(regexp = "^[a-zA-Z0-9._]+$", message = "can contain only letters, numbers, dots and underscores")
		String username,

		@NotBlank
		@Size(max = 254)
		@Pattern(regexp = ValidationPatterns.EMAIL, message = "must be a valid email address")
		String email,

		@NotBlank
		@Size(min = ValidationPatterns.PASSWORD_MIN_LENGTH, max = ValidationPatterns.PASSWORD_MAX_LENGTH)
		@Pattern(regexp = ValidationPatterns.PASSWORD, message = ValidationPatterns.PASSWORD_MESSAGE)
		String password) {
}
