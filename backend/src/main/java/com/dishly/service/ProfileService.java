package com.dishly.service;

import java.util.List;
import org.springframework.web.multipart.MultipartFile;
import com.dishly.dto.LocationResponse;
import com.dishly.dto.ProfileResponse;
import com.dishly.dto.RecipeCard;
import com.dishly.dto.UpdateProfileRequest;

public interface ProfileService {

	String AVATAR_URL_PREFIX = "/api/users/avatars/";

	/** Returns the public profile of an activated regular user. */
	ProfileResponse getProfile(String username);

	/** Returns the user's favorite recipe cards. */
	List<RecipeCard> getFavorites(long userId);

	/** Saves an existing recipe to the user's favorites. Repeated calls preserve the original save. */
	void addFavorite(long userId, long recipeId);

	/** Removes a recipe from the user's favorites if it is saved. */
	void removeFavorite(long userId, long recipeId);

	/** Updates the user's bio and location and returns the updated profile. */
	ProfileResponse updateProfile(long userId, UpdateProfileRequest request);

	/** Replaces the user's avatar and returns the updated profile. */
	ProfileResponse updateAvatar(long userId, MultipartFile file);

	/** Removes the user's avatar and returns the updated profile. */
	ProfileResponse removeAvatar(long userId);

	/** Deletes a recipe owned by the given user. */
	void deleteRecipe(long userId, long recipeId);

	/** Lists available profile locations sorted by label. */
	List<LocationResponse> getLocations();
}
