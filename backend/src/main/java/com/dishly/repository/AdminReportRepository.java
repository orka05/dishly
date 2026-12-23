package com.dishly.repository;

import java.util.List;
import java.util.Optional;

import com.dishly.dto.AdminReport;
import com.dishly.dto.ReportKind;

public interface AdminReportRepository {

	/** Lists reports that were not withdrawn, most recently created or decided first. */
	List<AdminReport> findAll();

	Optional<AdminReport> findById(long id);

	/**
	 * Records the decision only while the report is still new, so a concurrent withdrawal or decision cannot
	 * change it again. Returns what the report targets.
	 */
	Optional<ClaimedReport> decide(long id, String status, long adminId, String rejectionReason,
			boolean contentRemoved);

	/** Locks the profile while it still has the reported photo. */
	Optional<Long> lockProfile(long profileId, String avatarPath);

	/** Locks the recipe and returns its author. */
	Optional<Long> lockRecipeAuthor(long recipeId);

	/** Removes the profile photo if it is still the reported one. */
	boolean clearAvatar(long profileId, String avatarPath);

	/** Replaces the cover, or removes the gallery or step photo, with the given path. */
	boolean removeRecipePhoto(long recipeId, String path);

	record ClaimedReport(long reporterId, ReportKind kind, String title, Long recipeId, Long profileId,
			String reference) {}
}
