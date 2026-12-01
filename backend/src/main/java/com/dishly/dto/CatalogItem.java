package com.dishly.dto;

import java.time.OffsetDateTime;

public record CatalogItem(String code, String name, long usageCount, String examples, OffsetDateTime updatedAt) {}
