package com.dishly.dto;

import java.time.OffsetDateTime;

/** A report with the reported content, as administrators see it. */
public record AdminReport(long id, String reporter, ReportKind kind, String targetTitle, Long recipeId,
		String profile, String image, String reason, OffsetDateTime createdAt, String status,
		String rejectionReason, OffsetDateTime decidedAt, boolean contentRemoved) {}