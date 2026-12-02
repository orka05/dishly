package com.dishly.controller;

import java.util.List;

import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.MediaTypeFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.dishly.dto.ProfileResponse;
import com.dishly.dto.RecipeCard;
import com.dishly.dto.UpdateProfileRequest;
import com.dishly.service.AvatarStorage;
import com.dishly.service.ProfileService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/users")
public class ProfileController {

	private final ProfileService profileService;
	private final AvatarStorage avatarStorage;

	public ProfileController(ProfileService profileService, AvatarStorage avatarStorage) {
		this.profileService = profileService;
		this.avatarStorage = avatarStorage;
	}

	@GetMapping("/{username}")
	public ResponseEntity<ProfileResponse> getProfile(@PathVariable String username) {
		return ResponseEntity.ok(profileService.getProfile(username));
	}

	@GetMapping("/me/favorites")
	public ResponseEntity<List<RecipeCard>> getFavorites(@AuthenticationPrincipal Jwt jwt) {
		return ResponseEntity.ok(profileService.getFavorites(userId(jwt)));
	}

	@PutMapping("/me/favorites/{recipeId}")
	public ResponseEntity<Void> addFavorite(@AuthenticationPrincipal Jwt jwt, @PathVariable long recipeId) {
		profileService.addFavorite(userId(jwt), recipeId);
		return ResponseEntity.noContent().build();
	}

	@DeleteMapping("/me/favorites/{recipeId}")
	public ResponseEntity<Void> removeFavorite(@AuthenticationPrincipal Jwt jwt, @PathVariable long recipeId) {
		profileService.removeFavorite(userId(jwt), recipeId);
		return ResponseEntity.noContent().build();
	}

	@PutMapping("/me")
	public ResponseEntity<ProfileResponse> updateProfile(@AuthenticationPrincipal Jwt jwt,
			@Valid @RequestBody UpdateProfileRequest request) {
		return ResponseEntity.ok(profileService.updateProfile(userId(jwt), request));
	}

	@PostMapping(value = "/me/avatar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public ResponseEntity<ProfileResponse> updateAvatar(@AuthenticationPrincipal Jwt jwt,
			@RequestParam("file") MultipartFile file) {
		return ResponseEntity.ok(profileService.updateAvatar(userId(jwt), file));
	}

	@DeleteMapping("/me/avatar")
	public ResponseEntity<ProfileResponse> removeAvatar(@AuthenticationPrincipal Jwt jwt) {
		return ResponseEntity.ok(profileService.removeAvatar(userId(jwt)));
	}

	@DeleteMapping("/me/recipes/{recipeId}")
	public ResponseEntity<Void> deleteRecipe(@AuthenticationPrincipal Jwt jwt, @PathVariable long recipeId) {
		profileService.deleteRecipe(userId(jwt), recipeId);
		return ResponseEntity.noContent().build();
	}

	@GetMapping("/avatars/{fileName}")
	public ResponseEntity<Resource> getAvatar(@PathVariable String fileName) {
		return avatarStorage.load(fileName)
				.map(file -> ResponseEntity.ok()
						.contentType(MediaTypeFactory.getMediaType(file).orElse(MediaType.APPLICATION_OCTET_STREAM))
						.cacheControl(CacheControl.noCache())
						.body(file))
				.orElseGet(() -> ResponseEntity.notFound().build());
	}

	private static long userId(Jwt jwt) {
		return Long.parseLong(jwt.getSubject());
	}
}
