package com.dishly.dto;

public final class ValidationPatterns {

	public static final String EMAIL = "^[^\\s@]+@[^\\s@]+\\.[^\\s@]{2,}$";
	public static final String PASSWORD = "^(?=.*[a-zA-Z])(?=.*\\d).*$";
	public static final String PASSWORD_MESSAGE = "must contain at least one letter and one number";
	public static final int PASSWORD_MIN_LENGTH = 8;
	// BCrypt only uses the first 72 bytes of a password.
	public static final int PASSWORD_MAX_LENGTH = 72;

	private ValidationPatterns() {
	}
}
