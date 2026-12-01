package com.dishly.service;

import java.time.Instant;
import com.dishly.model.AppUser;

public interface JwtService {

	String USERNAME_CLAIM = "username";
	String EMAIL_CLAIM = "email";
	String ROLE_CLAIM = "role";

	/** Issues a signed access token and returns it with its expiration time. */
	IssuedToken issue(AppUser user);

	record IssuedToken(String value, Instant expiresAt) {
	}
}
