package com.dishly.service;

/** Sends account emails with one-time links: account activation and password reset. */
public interface AccountMailService {

	/** Sends the activation email for a newly registered user. */
	void onUserRegistered(UserRegisteredEvent event);

	/** Sends the password reset email. */
	void onPasswordResetRequested(PasswordResetRequestedEvent event);
}