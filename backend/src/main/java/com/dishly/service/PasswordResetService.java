package com.dishly.service;

public interface PasswordResetService {

	/**
	 * Emails a password reset link if an activated account uses the address. Unknown addresses are ignored
	 * silently, so the response does not reveal which emails are registered.
	 */
	void requestReset(String email);

	/** Sets a new password using a reset token. The token and older reset links stop working. */
	void resetPassword(String rawToken, String newPassword);
}
