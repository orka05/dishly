package com.dishly.service;

import java.util.Optional;

import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

public interface RecipeMediaStorage {

	long MAX_IMAGE_BYTES = 5 * 1024 * 1024;
	long MAX_VIDEO_BYTES = 100 * 1024 * 1024;

	/** Stores a recipe or step photo and returns its generated file name. */
	String saveImage(MultipartFile file);

	/** Stores a recipe video and returns its generated file name. */
	String saveVideo(MultipartFile file);

	/** Deletes the stored file if it exists. */
	void delete(String fileName);

	/** Returns the stored file as a resource if it exists. */
	Optional<Resource> load(String fileName);
}
