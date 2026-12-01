package com.dishly.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.server.ResponseStatusException;

import com.dishly.dto.UpdateProfileRequest;
import com.dishly.model.AppUser;
import com.dishly.model.Role;
import com.dishly.repository.AppUserRepository;
import com.dishly.repository.LocationRepository;
import com.dishly.repository.ProfileRecipeRepository;
import com.dishly.service.impl.ProfileServiceImpl;

class ProfileServiceTest {

	private final AppUserRepository userRepository = mock();
	private final LocationRepository locationRepository = mock();
	private final ProfileRecipeRepository recipeRepository = mock();
	private final AvatarStorage avatarStorage = mock();
	private final ProfileService service = new ProfileServiceImpl(userRepository, locationRepository, recipeRepository,
			avatarStorage);

	@Test
	void returnsProfileOfActivatedUser() {
		AppUser user = user(Role.USER, true);
		when(userRepository.findByUsernameIgnoreCase("cody")).thenReturn(Optional.of(user));
		when(recipeRepository.findByAuthor(7L)).thenReturn(List.of());

		assertThat(service.getProfile(" cody ").username()).isEqualTo("cody");
	}

	@Test
	void administratorsAndInactiveUsersHaveNoProfile() {
		when(userRepository.findByUsernameIgnoreCase("admin")).thenReturn(Optional.of(user(Role.ADMIN, true)));
		when(userRepository.findByUsernameIgnoreCase("new")).thenReturn(Optional.of(user(Role.USER, false)));

		assertNotFound(() -> service.getProfile("admin"));
		assertNotFound(() -> service.getProfile("new"));
	}

	@Test
	void blankBioIsStoredAsEmpty() {
		AppUser user = user(Role.USER, true);
		when(userRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(user));

		service.updateProfile(7L, new UpdateProfileRequest("   ", null));

		assertThat(user.getBio()).isNull();
	}

	@Test
	void cannotDeleteSomeoneElsesRecipe() {
		when(recipeRepository.deleteOwnRecipe(5L, 7L)).thenReturn(false);

		assertNotFound(() -> service.deleteRecipe(7L, 5L));
	}

	@Test
	void removesPreviousAvatarOnlyAfterCommit() {
		AppUser user = user(Role.USER, true);
		user.setAvatarPath("previous.png");
		when(userRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(user));

		TransactionSynchronizationManager.initSynchronization();
		try {
			service.removeAvatar(7L);
			verifyNoInteractions(avatarStorage);
			completeTransaction(TransactionSynchronization.STATUS_COMMITTED);
			verify(avatarStorage).delete("previous.png");
		} finally {
			TransactionSynchronizationManager.clearSynchronization();
		}
	}

	@Test
	void removesOnlyReplacementAvatarOnRollback() {
		AppUser user = user(Role.USER, true);
		user.setAvatarPath("previous.png");
		var file = new MockMultipartFile("file", new byte[] {1});
		when(userRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(user));
		when(avatarStorage.save(file)).thenReturn("replacement.png");

		TransactionSynchronizationManager.initSynchronization();
		try {
			service.updateAvatar(7L, file);
			completeTransaction(TransactionSynchronization.STATUS_ROLLED_BACK);
			verify(avatarStorage).save(file);
			verify(avatarStorage).delete("replacement.png");
			org.mockito.Mockito.verifyNoMoreInteractions(avatarStorage);
		} finally {
			TransactionSynchronizationManager.clearSynchronization();
		}
	}

	private static void completeTransaction(int status) {
		TransactionSynchronizationManager.getSynchronizations()
				.forEach(synchronization -> synchronization.afterCompletion(status));
	}

	private static AppUser user(Role role, boolean activated) {
		AppUser user = new AppUser("cody", "cody@example.com", "hash");
		ReflectionTestUtils.setField(user, "id", 7L);
		ReflectionTestUtils.setField(user, "role", role);
		if (activated) {
			user.activate();
		}
		return user;
	}

	private static void assertNotFound(org.assertj.core.api.ThrowableAssert.ThrowingCallable call) {
		assertThatThrownBy(call).isInstanceOfSatisfying(ResponseStatusException.class,
				ex -> assertThat(ex.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
	}
}
