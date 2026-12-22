package com.dishly.service.impl;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.dishly.dto.AvatarReportSubmission;
import com.dishly.dto.ContentReport;
import com.dishly.dto.ReportSubmission;
import com.dishly.dto.ReportTarget;
import com.dishly.repository.ContentReportRepository;
import com.dishly.service.ContentReportService;
import com.dishly.service.NotificationService;
import com.dishly.service.ProfileService;

@Service
public class ContentReportServiceImpl implements ContentReportService {
	private final ContentReportRepository repository;
	private final NotificationService notifications;

	public ContentReportServiceImpl(ContentReportRepository repository, NotificationService notifications) {
		this.repository = repository;
		this.notifications = notifications;
	}

	@Override
	public List<ReportTarget> targets(long recipeId) {
		return repository.findTargets(recipeId);
	}

	@Override
	public List<ContentReport> list(long userId) {
		return repository.findByReporter(userId);
	}

	@Transactional
	@Override
	public ContentReport create(long userId, ReportSubmission request) {
		ContentReport report = repository.insert(userId, request.recipeId(), request.kind(), request.reference(),
				request.reason().strip())
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Content unavailable."));
		notifyAdmins(report);
		return report;
	}

	@Transactional
	@Override
	public ContentReport reportAvatar(long userId, AvatarReportSubmission request) {
		// The client sends the avatar URL, while the stored path identifies the reported version.
		String prefix = ProfileService.AVATAR_URL_PREFIX;
		if (!request.reference().startsWith(prefix)) {
			throw avatarUnavailable();
		}
		ContentReport report = repository.insertAvatar(userId, request.username(),
				request.reference().substring(prefix.length()), request.reason().strip())
				.orElseThrow(ContentReportServiceImpl::avatarUnavailable);
		notifyAdmins(report);
		return report;
	}

	@Override
	public ContentReport withdraw(long userId, long id) {
		return repository.withdraw(userId, id)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No pending report."));
	}

	private void notifyAdmins(ContentReport report) {
		String subject = switch (report.kind()) {
			case RECIPE -> "recipe";
			case PHOTO -> "recipe photo";
			case AVATAR -> "profile photo";
		};
		notifications.notifyAdmins("NEW_REPORT", "New " + subject + " report for “" + report.targetTitle() + "”.",
				"/admin?report=" + report.id());
	}

	private static ResponseStatusException avatarUnavailable() {
		return new ResponseStatusException(HttpStatus.NOT_FOUND, "Profile photo unavailable.");
	}
}