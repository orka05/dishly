package com.dishly.service.impl;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.PathResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;
import com.dishly.service.AvatarStorage;
import org.springframework.web.server.ResponseStatusException;

/** Stores profile pictures on disk under {@code app.avatar-dir}. */
@Component
public class AvatarStorageImpl implements AvatarStorage {

	private static final Map<String, String> EXTENSIONS = Map.of(
			"image/jpeg", "jpg",
			"image/png", "png",
			"image/webp", "webp",
			"image/gif", "gif");

	private final Path directory;

	public AvatarStorageImpl(@Value("${app.avatar-dir:uploads/avatars}") String directory) {
		this.directory = Path.of(directory).toAbsolutePath().normalize();
	}

	/** Saves the image under a random name and returns that name. */
	@Override
	public String save(MultipartFile file) {
		String extension = EXTENSIONS.get(file.getContentType());
		if (extension == null) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Upload a JPG, PNG, WebP or GIF image.");
		}
		if (file.isEmpty() || file.getSize() > MAX_BYTES) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The image must be smaller than 2 MB.");
		}
		String fileName = UUID.randomUUID() + "." + extension;
		try (InputStream input = file.getInputStream()) {
			Files.createDirectories(directory);
			Files.copy(input, directory.resolve(fileName), StandardCopyOption.REPLACE_EXISTING);
		}
		catch (IOException ex) {
			throw new UncheckedIOException("Could not store the avatar", ex);
		}
		return fileName;
	}

	@Override
	public void delete(String fileName) {
		resolve(fileName).ifPresent(path -> {
			try {
				Files.deleteIfExists(path);
			}
			catch (IOException ex) {
				throw new UncheckedIOException("Could not delete the avatar", ex);
			}
		});
	}

	@Override
	public Optional<Resource> load(String fileName) {
		return resolve(fileName).filter(Files::isRegularFile).map(PathResource::new);
	}

	// Rejects names like "../secret" so only files inside the avatar directory can be read.
	private Optional<Path> resolve(String fileName) {
		if (fileName == null) {
			return Optional.empty();
		}
		Path path = directory.resolve(fileName).normalize();
		return path.getParent().equals(directory) ? Optional.of(path) : Optional.empty();
	}
}
