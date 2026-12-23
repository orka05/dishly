package com.dishly.service.impl;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.server.ResponseStatusException;

import com.dishly.dto.AdminReport;
import com.dishly.dto.ReportDecision;
import com.dishly.dto.ReportDecision.Outcome;
import com.dishly.dto.ReportKind;
import com.dishly.repository.AdminReportRepository;
import com.dishly.repository.AdminReportRepository.ClaimedReport;
import com.dishly.service.AdminReportService;
import com.dishly.service.AvatarStorage;
import com.dishly.service.NotificationService;
import com.dishly.service.RecipeManagementService;
import com.dishly.service.RecipeMediaStorage;

@Service
public class AdminReportServiceImpl implements AdminReportService {
	private final AdminReportRepository repository;
	private final NotificationService notifications;
	private final RecipeManagementService recipes;
	private final RecipeMediaStorage media;
	private final AvatarStorage avatars;

	public AdminReportServiceImpl(AdminReportRepository repository, NotificationService notifications,
			RecipeManagementService recipes, RecipeMediaStorage media, AvatarStorage avatars) {
		this.repository = repository;
		this.notifications = notifications;
		this.recipes = recipes;
		this.media = media;
		this.avatars = avatars;
	}

	@Override
	public List<AdminReport> list() {
		return repository.findAll();
	}

	@Override
	public AdminReport get(long id) {
		return repository.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
	}

	@Transactional
	@Override
	public void decide(long admin, long id, ReportDecision decision) {
		boolean rejected = decision.status() == Outcome.REJECTED;
		String reason = decision.reason() == null ? "" : decision.reason().strip();
		if (rejected && (reason.isBlank() || decision.remove())) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Rejection requires a reason and cannot remove content.");
		}
		var pending = repository.decide(id, decision.status().name(), admin, rejected ? reason : null,
				decision.remove()).orElseThrow(AdminReportServiceImpl::conflict);

		if (!rejected) handleAccepted(id, pending, decision.remove(), reason);
		String result = rejected ? "rejected. Reason: " + reason
				: decision.remove() ? "accepted. The reported content was removed." : "accepted.";
		notifications.notifyUser(pending.reporterId(), "REPORT_DECISION",
				"Your report for “" + pending.title() + "” was " + result, "/profile?tab=reports&report=" + id);
	}

	private void handleAccepted(long id, ClaimedReport target, boolean remove, String instructions) {
		// Lock the owner or recipe before checking the reported version and before any deletion.
		boolean avatar = target.kind() == ReportKind.AVATAR;
		var owner = avatar
				? repository.lockProfile(target.profileId(), target.reference())
				: repository.lockRecipeAuthor(target.recipeId());
		if (owner.isEmpty() || (target.kind() == ReportKind.PHOTO && get(id).image() == null)) {
			// Already unavailable content can be closed without warning the owner about a replacement.
			if (remove || !instructions.isBlank()) throw conflict();
			return;
		}
		String subject = switch (target.kind()) {
			case AVATAR -> "your profile photo";
			case PHOTO -> "the photo in your recipe “" + target.title() + "”";
			case RECIPE -> "your recipe “" + target.title() + "”";
		};
		String editLink = avatar ? "/profile" : "/recipes/" + target.recipeId() + "/edit";
		if (remove) {
			remove(target, owner.get());
			notifications.notifyUser(owner.get(), "CONTENT_REMOVED", "An administrator removed " + subject + ".",
					target.kind() == ReportKind.RECIPE ? null : editLink);
		} else {
			if (instructions.isBlank()) {
				throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Explain what the owner needs to correct.");
			}
			notifications.notifyUser(owner.get(), "CONTENT_CORRECTION", "Please update " + subject + ". " + instructions,
					editLink);
		}
	}

	private void remove(ClaimedReport target, long author) {
		if (target.kind() == ReportKind.AVATAR) {
			if (!repository.clearAvatar(target.profileId(), target.reference())) throw conflict();
			afterCommit(() -> avatars.delete(target.reference()));
			return;
		}
		long recipe = target.recipeId();
		if (target.kind() == ReportKind.RECIPE) {
			recipes.deleteRecipe(author, recipe);
			return;
		}
		String path = target.reference();
		if (!repository.removeRecipePhoto(recipe, path)) throw conflict();
		if (path.startsWith(RecipeManagementService.MEDIA_PATH_PREFIX)) {
			afterCommit(() -> media.delete(path.substring(RecipeManagementService.MEDIA_PATH_PREFIX.length())));
		}
	}

	private static void afterCommit(Runnable cleanup) {
		TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
			@Override
			public void afterCompletion(int status) {
				if (status == STATUS_COMMITTED) cleanup.run();
			}
		});
	}

	private static ResponseStatusException conflict() {
		return new ResponseStatusException(HttpStatus.CONFLICT, "Report or content has changed.");
	}
}