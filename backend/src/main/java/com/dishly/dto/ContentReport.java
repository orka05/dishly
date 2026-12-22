package com.dishly.dto;

import java.time.OffsetDateTime;

/** A report as its author sees it. */
public record ContentReport(long id, Long recipeId, String targetTitle, ReportKind kind, String reference,
		String reason, OffsetDateTime createdAt, String status) {}