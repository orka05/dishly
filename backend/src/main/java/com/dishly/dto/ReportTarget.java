package com.dishly.dto;

/** Content of a recipe that can be reported. */
public record ReportTarget(ReportKind kind, String reference) {}