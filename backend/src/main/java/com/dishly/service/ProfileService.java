package com.dishly.service;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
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
import com.dishly.repository.ProfileRecipeRepository;

@Service
public class ProfileService {

	public static final String AVATAR_URL_PREFIX = "/api/users/avatars/";

	private final AppUserRepository userRepository;
	private final LocationRepository locationRepository;
	private final ProfileRecipeRepository recipeRepository;
	private final AvatarStorage avatarStorage;

	public ProfileService(AppUserRepository userRepository, LocationRepository locationRepository,
			ProfileRecipeRepository recipeRepository, AvatarStorage avatarStorage) {
		this.userRepository = userRepository;
		this.locationRepository = locationRepository;
		this.recipeRepository = recipeRepository;
		this.avatarStorage = avatarStorage;
	}

	/** Only activated regular users have a profile; administrators do not. */
	@Transactional(readOnly = true)
	public ProfileResponse getProfile(String username) {
		AppUser user = userRepository.findByUsernameIgnoreCase(username.strip())
				.filter(candidate -> candidate.getRole() == Role.USER && candidate.isActivated())
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Profile not found."));
		return toResponse(user);
	}

	@Transactional(readOnly = true)
	public List<RecipeCard> getFavorites(long userId) {
		return recipeRepository.findFavorites(userId);
	}

	@Transactional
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
	public ProfileResponse updateAvatar(long userId, MultipartFile file) {
		AppUser user = findUser(userId);
		String previous = user.getAvatarPath();
		user.setAvatarPath(avatarStorage.save(file));
		avatarStorage.delete(previous);
		return toResponse(user);
	}

	@Transactional
	public ProfileResponse removeAvatar(long userId) {
		AppUser user = findUser(userId);
		avatarStorage.delete(user.getAvatarPath());
		user.setAvatarPath(null);
		return toResponse(user);
	}

	@Transactional
	public void deleteRecipe(long userId, long recipeId) {
		if (!recipeRepository.deleteOwnRecipe(recipeId, userId)) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Recipe not found.");
		}
	}

	@Transactional(readOnly = true)
	public List<LocationResponse> getLocations() {
		return locationRepository.findAll().stream()
				.map(LocationResponse::from)
				.sorted((a, b) -> a.label().compareToIgnoreCase(b.label()))
				.toList();
	}

	private AppUser findUser(long userId) {
		return userRepository.findById(userId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found."));
	}

	private ProfileResponse toResponse(AppUser user) {
		List<RecipeCard> recipes = recipeRepository.findByAuthor(user.getId());
		String avatarUrl = user.getAvatarPath() == null ? null : AVATAR_URL_PREFIX + user.getAvatarPath();
		return new ProfileResponse(user.getUsername(), avatarUrl, LocationResponse.from(user.getLocation()),
				user.getBio(), recipes.size(), recipes);
	}
}