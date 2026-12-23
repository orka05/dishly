package com.dishly.service;

import java.util.List;

import com.dishly.dto.AvatarReportSubmission;
import com.dishly.dto.ContentReport;
import com.dishly.dto.ReportSubmission;
import com.dishly.dto.ReportTarget;

public interface ContentReportService {

	/** Lists what can be reported on a recipe: the recipe itself and its current photos. */
	List<ReportTarget> targets(long recipeId);

	/** Lists the user's own reports, newest first. */
	List<ContentReport> list(long userId);

	/** Reports someone else's recipe or recipe photo and notifies the administrators. */
	ContentReport create(long userId, ReportSubmission request);

	/** Reports another user's current profile photo and notifies the administrators. */
	ContentReport reportAvatar(long userId, AvatarReportSubmission request);

	/** Withdraws the user's report while it has not been reviewed yet. */
	ContentReport withdraw(long userId, long id);
}
