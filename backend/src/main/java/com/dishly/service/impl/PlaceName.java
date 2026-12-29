package com.dishly.service.impl;

import java.util.regex.Pattern;

final class PlaceName {
	private static final Pattern PLACE = Pattern.compile("(?=.*\\p{L})[\\p{L}\\p{M}\\p{N}\\p{Zs}\\p{Pd}.,'’()&]+");

	private PlaceName() {}

	static boolean isValid(String value) {
		return PLACE.matcher(value).matches();
	}
}
