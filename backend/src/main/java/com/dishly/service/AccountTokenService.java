package com.dishly.service;

import java.time.Duration;
import com.dishly.model.AccountToken;
import com.dishly.model.AppUser;
import com.dishly.model.TokenPurpose;

public interface AccountTokenService {

	/** Creates an expiring account token and returns its raw value. */
	String issue(AppUser user, TokenPurpose purpose, Duration validity);

	/** Looks up the token by its raw value and checks that it has the expected purpose. */
	AccountToken find(String rawToken, TokenPurpose purpose);

	/** Invalidates the user's unused tokens with the given purpose. */
	void revokeAll(AppUser user, TokenPurpose purpose);
}
