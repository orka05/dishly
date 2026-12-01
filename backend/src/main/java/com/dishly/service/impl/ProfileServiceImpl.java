package com.dishly.service.impl;

import java.io.UncheckedIOException;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import com.dishly.dto.LocationResponse;
import com.dishly.dto.ProfileResponse;
import com.dishly.dto.RecipeCard;
import com.dishly.dto.UpdateProfileRequest;
import com.dishly.model.AppUser;
import com.dishly.model.Location;
import com.dishly.model.Role;
import com.dishly.repository.AppUserRepository;
import com.dishly.repository.LocationRepository;
import com.dishly.service.AvatarStorage;
import com.dishly.service.ProfileService;
import com.dishly.repository.ProfileRecipeRepository;

@Service
public class ProfileServiceImpl implements ProfileService {

	private static final Logger log = LoggerFactory.getLogger(ProfileService.class);

	private final AppUserRepository userRepository;
	private final LocationRepository locationRepository;
	private final ProfileRecipeRepository recipeRepository;
	private final AvatarStorage avatarStorage;

	public ProfileServiceImpl(AppUserRepository userRepository, LocationRepository locationRepository,
			ProfileRecipeRepository recipeRepository, AvatarStorage avatarStorage) {
		this.userRepository = userRepository;
		this.locationRepository = locationRepository;
		this.recipeRepository = recipeRepository;
		this.avatarStorage = avatarStorage;
	}

	/** Only activated regular users have a profile; administrators do not. */
	@Transactional(readOnly = true)
	@Override
	public ProfileResponse getProfile(String username) {
		AppUser user = userRepository.findByUsernameIgnoreCase(username.strip())
				.filter(candidate -> candidate.getRole() == Role.USER && candidate.isActivated())
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Profile not found."));
		return toResponse(user);
	}

	@Transactional(readOnly = true)
	@Override
	public List<RecipeCard> getFavorites(long userId) {
		return recipeRepository.findFavorites(userId);
	}

	@Override
	@Transactional
	public void addFavorite(long userId, long recipeId) {
		if (!recipeRepository.saveFavorite(userId, recipeId)) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Recipe not found.");
		}
	}

	@Override
	@Transactional
	public void removeFavorite(long userId, long recipeId) {
		recipeRepository.deleteFavorite(userId, recipeId);
	}

	@Transactional
	@Override
	public ProfileResponse updateProfile(long userId, UpdateProfileRequest request) {
		AppUser user = findUser(userId);
		Location location = request.locationId() == null ? null
				: locationRepository.findById(request.locationId())
						.orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown region."));
		String bio = request.bio() == null || request.bio().isBlank() ? null : request.bio().strip();
		user.updateProfile(bio, location);
		return toResponse(user);
	}

	@Transactional
	@Override
	public ProfileResponse updateAvatar(long userId, MultipartFile file) {
		AppUser user = findUser(userId);
		replaceAvatar(user, avatarStorage.save(file));
		return toResponse(user);
	}

	@Transactional
	@Override
	public ProfileResponse removeAvatar(long userId) {
		AppUser user = findUser(userId);
		replaceAvatar(user, null);
		return toResponse(user);
	}

	private void replaceAvatar(AppUser user, String replacement) {
		String previous = user.getAvatarPath();
		TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
			@Override
			public void afterCompletion(int status) {
				if (status == STATUS_COMMITTED) {
					deleteAvatarFile(previous);
				} else if (status == STATUS_ROLLED_BACK) {
					deleteAvatarFile(replacement);
				}
			}
		});
		user.setAvatarPath(replacement);
	}

	private void deleteAvatarFile(String fileName) {
		if (fileName == null) return;
		try {
			avatarStorage.delete(fileName);
		} catch (UncheckedIOException ex) {
			log.warn("Could not clean up avatar {}", fileName, ex);
		}
	}

	@Transactional
	@Override
	public void deleteRecipe(long userId, long recipeId) {
		if (!recipeRepository.deleteOwnRecipe(recipeId, userId)) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Recipe not found.");
		}
	}

	@Transactional(readOnly = true)
	@Override
	public List<LocationResponse> getLocations() {
		return locationRepository.findAll().stream()
				.map(LocationResponse::from)
				.sorted((a, b) -> a.label().compareToIgnoreCase(b.label()))
				.toList();
	}

	private AppUser findUser(long userId) {
		return userRepository.findByIdForUpdate(userId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found."));
	}

	private ProfileResponse toResponse(AppUser user) {
		List<RecipeCard> recipes = recipeRepository.findByAuthor(user.getId());
		String avatarUrl = user.getAvatarPath() == null ? null : AVATAR_URL_PREFIX + user.getAvatarPath();
		return new ProfileResponse(user.getUsername(), avatarUrl, LocationResponse.from(user.getLocation()),
				user.getBio(), recipes.size(), recipes);
	}
}
