package com.dishly.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.dishly.config.AppProperties;
import com.dishly.exception.InvalidTokenException;
import com.dishly.model.AccountToken;
import com.dishly.model.AppUser;
import com.dishly.model.TokenPurpose;
import com.dishly.repository.AppUserRepository;
import com.dishly.service.impl.PasswordResetServiceImpl;

class PasswordResetServiceTest {

	private static final String TOKEN = "raw-token";
	private static final Duration VALIDITY = Duration.ofHours(1);

	private final AppUserRepository userRepository = mock();
	private final AccountTokenService tokenService = mock();
	private final PasswordEncoder passwordEncoder = mock();
	private final ApplicationEventPublisher eventPublisher = mock();

	private PasswordResetService service;

	@BeforeEach
	void setUp() {
		var properties = new AppProperties("http://localhost:4200", Duration.ofHours(24), "Dishly <no-reply@test>",
				VALIDITY);
		service = new PasswordResetServiceImpl(userRepository, tokenService, passwordEncoder, eventPublisher, properties);
	}

	@Test
	void requestResetRevokesOlderLinksAndEmailsANewOne() {
		AppUser user = activatedUser();
		when(userRepository.findByEmailIgnoreCase("cody@example.com")).thenReturn(Optional.of(user));
		when(tokenService.issue(user, TokenPurpose.PASSWORD_RESET, VALIDITY)).thenReturn(TOKEN);

		service.requestReset(" cody@example.com ");

		verify(tokenService).revokeAll(user, TokenPurpose.PASSWORD_RESET);
		verify(eventPublisher).publishEvent(new PasswordResetRequestedEvent("cody", "cody@example.com", TOKEN));
	}

	@Test
	void requestResetIgnoresUnknownAndInactiveAccounts() {
		when(userRepository.findByEmailIgnoreCase("inactive@example.com"))
				.thenReturn(Optional.of(new AppUser("inactive", "inactive@example.com", "hashed")));

		service.requestReset("unknown@example.com");
		service.requestReset("inactive@example.com");

		verifyNoInteractions(tokenService, eventPublisher);
	}

	@Test
	void resetPasswordChangesPasswordAndInvalidatesResetLinks() {
		AppUser user = activatedUser();
		AccountToken token = newToken(user, Instant.now().plusSeconds(60));
		when(tokenService.find(TOKEN, TokenPurpose.PASSWORD_RESET)).thenReturn(token);
		when(passwordEncoder.encode("newSecret1")).thenReturn("new-hash");

		service.resetPassword(TOKEN, "newSecret1");

		assertThat(user.getPasswordHash()).isEqualTo("new-hash");
		assertThat(token.isUsed()).isTrue();
		verify(tokenService).revokeAll(user, TokenPurpose.PASSWORD_RESET);
	}

	@Test
	void resetPasswordRejectsExpiredAndUsedLinks() {
		AppUser user = activatedUser();
		AccountToken used = newToken(user, Instant.now().plusSeconds(60));
		used.markUsed();
		when(tokenService.find("expired", TokenPurpose.PASSWORD_RESET))
				.thenReturn(newToken(user, Instant.now().minusSeconds(1)));
		when(tokenService.find("used", TokenPurpose.PASSWORD_RESET)).thenReturn(used);

		assertThatThrownBy(() -> service.resetPassword("expired", "newSecret1"))
				.isInstanceOf(InvalidTokenException.class);
		assertThatThrownBy(() -> service.resetPassword("used", "newSecret1"))
				.isInstanceOf(InvalidTokenException.class);
		assertThat(user.getPasswordHash()).isEqualTo("hashed");
		verify(passwordEncoder, never()).encode(any());
	}

	private static AppUser activatedUser() {
		AppUser user = new AppUser("cody", "cody@example.com", "hashed");
		user.activate();
		return user;
	}

	private static AccountToken newToken(AppUser user, Instant expiresAt) {
		return new AccountToken(new byte[32], user, TokenPurpose.PASSWORD_RESET, expiresAt);
	}
}
