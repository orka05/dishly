package com.dishly.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import com.dishly.dto.UpdateProfileRequest;
import com.dishly.model.AppUser;
import com.dishly.model.Role;
import com.dishly.repository.AppUserRepository;
import com.dishly.repository.LocationRepository;
import com.dishly.repository.ProfileRecipeRepository;

class ProfileServiceTest {

	private final AppUserRepository userRepository = mock();
	private final LocationRepository locationRepository = mock();
	private final ProfileRecipeRepository recipeRepository = mock();
	private final ProfileService service = new ProfileService(userRepository, locationRepository, recipeRepository,
			mock(AvatarStorage.class));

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
		when(userRepository.findById(7L)).thenReturn(Optional.of(user));

		service.updateProfile(7L, new UpdateProfileRequest("   ", null));

		assertThat(user.getBio()).isNull();
	}

	@Test
	void cannotDeleteSomeoneElsesRecipe() {
		when(recipeRepository.deleteOwnRecipe(5L, 7L)).thenReturn(false);

		assertNotFound(() -> service.deleteRecipe(7L, 5L));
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