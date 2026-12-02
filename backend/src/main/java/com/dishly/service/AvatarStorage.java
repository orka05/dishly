package com.dishly.service;

import java.util.Optional;
import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

public interface AvatarStorage {

	long MAX_BYTES = 2 * 1024 * 1024;

	/** Stores an avatar and returns its generated file name. */
	String save(MultipartFile file);

	/** Deletes the stored avatar if the file exists. */
	void delete(String fileName);

	/** Returns the stored avatar as a resource if the file exists. */
	Optional<Resource> load(String fileName);
}
