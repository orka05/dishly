package com.dishly.dto;

/** Bounds of known places in a country or a region, including places without recipes. */
public record MapArea(String country, String region, double south, double west, double north, double east) {}
