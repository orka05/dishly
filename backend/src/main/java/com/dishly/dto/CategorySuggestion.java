package com.dishly.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

public record CategorySuggestion(UUID id, String name, String ingredient, String author,
		String explanation, String status, OffsetDateTime createdAt, String approvedName) {}
