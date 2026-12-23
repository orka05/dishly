package com.dishly.dto;

import jakarta.validation.constraints.NotNull;

public record ReportDecision(@NotNull Outcome status, String reason, boolean remove) {

	public enum Outcome {
		ACCEPTED, REJECTED
	}
}