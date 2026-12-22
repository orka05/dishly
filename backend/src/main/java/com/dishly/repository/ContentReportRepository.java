package com.dishly.repository;

import java.util.List;
import java.util.Optional;

import com.dishly.dto.ContentReport;
import com.dishly.dto.ReportKind;
import com.dishly.dto.ReportTarget;

public interface ContentReportRepository {

	/** Lists the recipe and its current photos. */
	List<ReportTarget> findTargets(long recipeId);

	/** Lists the reporter's reports, newest first. */
	List<ContentReport> findByReporter(long reporterId);

	/** Saves a report for a current target of someone else's recipe. Empty if the target is unavailable. */
	Optional<ContentReport> insert(long reporterId, long recipeId, ReportKind kind, String reference, String reason);

	/** Saves a report for the current profile photo of another active user. Empty if it is unavailable. */
	Optional<ContentReport> insertAvatar(long reporterId, String username, String avatarPath, String reason);

	/** Withdraws the reporter's report while it is still new. */
	Optional<ContentReport> withdraw(long reporterId, long id);
}
