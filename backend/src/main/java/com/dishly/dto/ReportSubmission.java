package com.dishly.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record ReportSubmission(@Positive long recipeId, @NotNull ReportKind kind, @NotBlank String reference,
		@NotBlank String reason) {}