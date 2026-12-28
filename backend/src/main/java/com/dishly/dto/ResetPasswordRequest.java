package com.dishly.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Mirrors the password rules of {@link RegisterRequest}. */
public record ResetPasswordRequest(
		@NotBlank
		String token,

		@NotBlank
		@Size(min = ValidationPatterns.PASSWORD_MIN_LENGTH, max = ValidationPatterns.PASSWORD_MAX_LENGTH)
		@Pattern(regexp = ValidationPatterns.PASSWORD, message = ValidationPatterns.PASSWORD_MESSAGE)
		String password) {
}
