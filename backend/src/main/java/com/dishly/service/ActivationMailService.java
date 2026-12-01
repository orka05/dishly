package com.dishly.service;

public interface ActivationMailService {

	/** Sends the activation email for a newly registered user. */
	void onUserRegistered(UserRegisteredEvent event);
}
