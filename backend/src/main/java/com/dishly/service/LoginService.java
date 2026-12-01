package com.dishly.service;

import java.util.Optional;
import com.dishly.dto.LoginRequest;
import com.dishly.dto.LoginResponse;
import com.dishly.model.AppUser;

public interface LoginService {

	/** Authenticates an activated user and returns their access token and user details. */
	LoginResponse login(LoginRequest request);

	/** Finds a user by ID, or returns an empty result when no user exists. */
	Optional<AppUser> findById(Long id);
}
