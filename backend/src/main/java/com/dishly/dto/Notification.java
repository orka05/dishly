package com.dishly.dto;

import java.time.OffsetDateTime;

public record Notification(long id, String type, String message, String link, OffsetDateTime createdAt,
		boolean read) {}
