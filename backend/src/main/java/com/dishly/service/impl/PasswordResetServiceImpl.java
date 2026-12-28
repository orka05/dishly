package com.dishly.service.impl;

import java.time.Instant;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.dishly.config.AppProperties;
import com.dishly.exception.InvalidTokenException;
import com.dishly.model.AccountToken;
import com.dishly.model.AppUser;
import com.dishly.model.TokenPurpose;
import com.dishly.repository.AppUserRepository;
import com.dishly.service.AccountTokenService;
import com.dishly.service.PasswordResetRequestedEvent;
import com.dishly.service.PasswordResetService;

@Service
public class PasswordResetServiceImpl implements PasswordResetService {

	private final AppUserRepository userRepository;
	private final AccountTokenService tokenService;
	private final PasswordEncoder passwordEncoder;
	private final ApplicationEventPublisher eventPublisher;
	private final AppProperties properties;

	public PasswordResetServiceImpl(AppUserRepository userRepository, AccountTokenService tokenService,
			PasswordEncoder passwordEncoder, ApplicationEventPublisher eventPublisher, AppProperties properties) {
		this.userRepository = userRepository;
		this.tokenService = tokenService;
		this.passwordEncoder = passwordEncoder;
		this.eventPublisher = eventPublisher;
		this.properties = properties;
	}

	@Transactional
	@Override
	public void requestReset(String email) {
		userRepository.findByEmailIgnoreCase(email.strip())
				.filter(AppUser::isActivated)
				.ifPresent(this::sendResetLink);
	}

	@Transactional
	@Override
	public void resetPassword(String rawToken, String newPassword) {
		AccountToken token = tokenService.find(rawToken, TokenPurpose.PASSWORD_RESET);
		if (token.isUsed() || token.isExpired(Instant.now())) {
			throw new InvalidTokenException("The reset link has expired or was already used.");
		}

		AppUser user = token.getUser();
		user.changePassword(passwordEncoder.encode(newPassword));
		token.markUsed();
		tokenService.revokeAll(user, TokenPurpose.PASSWORD_RESET);
	}

	/** Only the newest link works, so a link from an older email cannot be used later. */
	private void sendResetLink(AppUser user) {
		tokenService.revokeAll(user, TokenPurpose.PASSWORD_RESET);
		String resetToken = tokenService.issue(user, TokenPurpose.PASSWORD_RESET,
				properties.passwordResetTokenValidity());
		eventPublisher.publishEvent(new PasswordResetRequestedEvent(user.getUsername(), user.getEmail(), resetToken));
	}
}
