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
import org.springframework.web.server.ResponseStatusException;

import com.dishly.service.RecipeMediaStorage;

/** Stores recipe photos and videos on disk under {@code app.recipe-media-dir}. */
@Component
public class RecipeMediaStorageImpl implements RecipeMediaStorage {

	private static final Map<String, String> IMAGE_EXTENSIONS = Map.of(
			"image/jpeg", "jpg",
			"image/png", "png",
			"image/webp", "webp");

	private static final Map<String, String> VIDEO_EXTENSIONS = Map.of(
			"video/mp4", "mp4",
			"video/webm", "webm",
			"video/quicktime", "mov");

	private final Path directory;

	public RecipeMediaStorageImpl(@Value("${app.recipe-media-dir:uploads/recipes}") String directory) {
		this.directory = Path.of(directory).toAbsolutePath().normalize();
	}

	@Override
	public String saveImage(MultipartFile file) {
		return save(file, IMAGE_EXTENSIONS, MAX_IMAGE_BYTES, "Upload JPG, PNG or WebP photos.",
				"Photos must be smaller than 5 MB.");
	}

	@Override
	public String saveVideo(MultipartFile file) {
		return save(file, VIDEO_EXTENSIONS, MAX_VIDEO_BYTES, "Upload an MP4, WebM or MOV video.",
				"The video must be smaller than 100 MB.");
	}

	@Override
	public void delete(String fileName) {
		resolve(fileName).ifPresent(path -> {
			try {
				Files.deleteIfExists(path);
			}
			catch (IOException ex) {
				throw new UncheckedIOException("Could not delete recipe media", ex);
			}
		});
	}

	@Override
	public Optional<Resource> load(String fileName) {
		return resolve(fileName).filter(Files::isRegularFile).map(PathResource::new);
	}

	private String save(MultipartFile file, Map<String, String> extensions, long maxBytes, String wrongType,
			String tooLarge) {
		String extension = extensions.get(file.getContentType());
		if (extension == null) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, wrongType);
		}
		if (file.isEmpty() || file.getSize() > maxBytes) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, tooLarge);
		}
		String fileName = UUID.randomUUID() + "." + extension;
		try (InputStream input = file.getInputStream()) {
			Files.createDirectories(directory);
			Files.copy(input, directory.resolve(fileName), StandardCopyOption.REPLACE_EXISTING);
		}
		catch (IOException ex) {
			throw new UncheckedIOException("Could not store recipe media", ex);
		}
		return fileName;
	}

	// Rejects names like "../secret" so only files inside the media directory can be read.
	private Optional<Path> resolve(String fileName) {
		if (fileName == null) {
			return Optional.empty();
		}
		Path path = directory.resolve(fileName).normalize();
		return path.getParent().equals(directory) ? Optional.of(path) : Optional.empty();
	}
}
