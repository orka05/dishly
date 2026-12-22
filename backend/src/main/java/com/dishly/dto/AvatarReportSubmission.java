package com.dishly.dto;

import jakarta.validation.constraints.NotBlank;

public record AvatarReportSubmission(@NotBlank String username, @NotBlank String reference,
		@NotBlank String reason) {}