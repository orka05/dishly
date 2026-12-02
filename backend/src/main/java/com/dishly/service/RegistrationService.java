package com.dishly.service;

import com.dishly.dto.RegisterRequest;
import com.dishly.model.AppUser;

public interface RegistrationService {

	String TAKEN = "taken";

	/** Checks whether the username is available for registration. */
	boolean isUsernameAvailable(String username);

	/** Checks whether the email address is available for registration. */
	boolean isEmailAvailable(String email);

	/** Registers a new user and starts the account activation process. */
	AppUser register(RegisterRequest request);

	/** Activates an account using its activation token. */
	void activate(String rawToken);
}
