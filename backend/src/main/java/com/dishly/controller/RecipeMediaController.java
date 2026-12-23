package com.dishly.controller;

import java.time.Duration;

import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.MediaTypeFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.dishly.service.RecipeMediaStorage;

/** Serves uploaded recipe photos and videos; stored paths start with {@code /recipes/media/}. */
@RestController
@RequestMapping("/api/recipes/media")
public class RecipeMediaController {

	private final RecipeMediaStorage mediaStorage;

	public RecipeMediaController(RecipeMediaStorage mediaStorage) {
		this.mediaStorage = mediaStorage;
	}

	/** Files get a new random name on every upload, so browsers may cache them indefinitely. */
	@GetMapping("/{fileName}")
	public ResponseEntity<Resource> getMedia(@PathVariable String fileName) {
		return mediaStorage.load(fileName)
				.map(file -> ResponseEntity.ok()
						.contentType(MediaTypeFactory.getMediaType(file).orElse(MediaType.APPLICATION_OCTET_STREAM))
						.cacheControl(CacheControl.maxAge(Duration.ofDays(365)).cachePublic().immutable())
						.<Resource>body(file))
				.orElseGet(() -> ResponseEntity.notFound().build());
	}
}
