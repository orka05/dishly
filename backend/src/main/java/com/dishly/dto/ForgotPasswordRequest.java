package com.dishly.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ForgotPasswordRequest(
		@NotBlank
		@Size(max = 254)
		@Pattern(regexp = ValidationPatterns.EMAIL, message = "must be a valid email address")
		String email) {
}
