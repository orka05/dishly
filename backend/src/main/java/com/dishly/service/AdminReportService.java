package com.dishly.service;

import java.time.OffsetDateTime;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.server.ResponseStatusException;

import com.dishly.service.ContentReportService.Kind;
import jakarta.validation.constraints.NotNull;

@Service
public class AdminReportService {
	public enum Outcome { ACCEPTED, REJECTED }
	public record Decision(@NotNull Outcome status, String reason, boolean remove) {}
	public record Report(long id, String reporter, Kind kind, String targetTitle, Long recipeId, String profile,
			String image, String reason, OffsetDateTime createdAt, String status, String rejectionReason,
			OffsetDateTime decidedAt, boolean contentRemoved) {}
	private record Pending(long reporterId, Kind kind, String title, Long recipeId, Long profileId, String reference) {}

	private static final String SELECT = """
			SELECT c.id, u.username AS reporter, c.target_type AS kind, c.target_title,
			       r.id AS recipe_id, p.username AS profile,
			       CASE WHEN c.target_type = 'RECIPE' THEN r.cover_image_path
			            WHEN c.target_type = 'AVATAR' AND c.target_ref = p.avatar_path
			                THEN '/api/users/avatars/' || p.avatar_path
			            WHEN c.target_type = 'PHOTO' AND (c.target_ref = r.cover_image_path
			                OR EXISTS (SELECT 1 FROM recipe_images WHERE recipe_id = r.id AND image_path = c.target_ref)
			                OR EXISTS (SELECT 1 FROM recipe_step_images WHERE recipe_id = r.id AND image_path = c.target_ref))
			                THEN c.target_ref END AS image,
			       c.reason, c.created_at, c.status, c.rejection_reason, c.decided_at, c.content_removed
			FROM content_reports c JOIN app_users u ON u.id = c.reporter_id
			LEFT JOIN recipes r ON r.id = c.recipe_id
			LEFT JOIN app_users p ON p.id = c.profile_id
			WHERE c.status <> 'WITHDRAWN'
			""";

	private final JdbcClient jdbc;
	private final NotificationService notifications;
	private final RecipeManagementService recipes;
	private final RecipeMediaStorage media;
	private final AvatarStorage avatars;

	public AdminReportService(JdbcClient jdbc, NotificationService notifications, RecipeManagementService recipes,
			RecipeMediaStorage media, AvatarStorage avatars) {
		this.jdbc = jdbc;
		this.notifications = notifications;
		this.recipes = recipes;
		this.media = media;
		this.avatars = avatars;
	}

	public List<Report> list() {
		return jdbc.sql(SELECT + " ORDER BY coalesce(c.decided_at, c.created_at) DESC, c.id DESC")
				.query(Report.class).list();
	}

	public Report get(long id) {
		return jdbc.sql(SELECT + " AND c.id = ?").param(id).query(Report.class).optional()
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
	}

	@Transactional
	public void decide(long admin, long id, Decision decision) {
		boolean rejected = decision.status() == Outcome.REJECTED;
		String reason = decision.reason() == null ? "" : decision.reason().strip();
		if (rejected && (reason.isBlank() || decision.remove())) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Rejection requires a reason and cannot remove content.");
		}
		// Claim only an active report. A concurrent withdrawal or decision cannot change it again.
		var pending = jdbc.sql("""
				UPDATE content_reports SET status = ?, decided_at = now(), decided_by = ?,
				       rejection_reason = ?, content_removed = ?
				WHERE id = ? AND status = 'NEW'
				RETURNING reporter_id, target_type AS kind, target_title AS title, recipe_id, profile_id,
				          target_ref AS reference
				""").params(decision.status().name(), admin, rejected ? reason : null, decision.remove(), id)
				.query(Pending.class).optional().orElseThrow(AdminReportService::conflict);

		if (!rejected) handleAccepted(id, pending, decision.remove(), reason);
		String result = rejected ? "rejected. Reason: " + reason
				: decision.remove() ? "accepted. The reported content was removed." : "accepted.";
		notifications.notifyUser(pending.reporterId(), "REPORT_DECISION",
				"Your report for “" + pending.title() + "” was " + result, "/profile?tab=reports&report=" + id);
	}

	private void handleAccepted(long id, Pending target, boolean remove, String instructions) {
		// Lock the owner or recipe before checking the reported version and before any deletion.
		boolean avatar = target.kind() == Kind.AVATAR;
		var owner = avatar
				? jdbc.sql("SELECT id FROM app_users WHERE id = ? AND avatar_path = ? FOR UPDATE")
						.params(target.profileId(), target.reference()).query(Long.class).optional()
				: jdbc.sql("SELECT author_id FROM recipes WHERE id = ? FOR UPDATE")
						.param(target.recipeId()).query(Long.class).optional();
		if (owner.isEmpty() || (target.kind() == Kind.PHOTO && get(id).image() == null)) {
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
					target.kind() == Kind.RECIPE ? null : editLink);
		} else {
			if (instructions.isBlank()) {
				throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Explain what the owner needs to correct.");
			}
			notifications.notifyUser(owner.get(), "CONTENT_CORRECTION", "Please update " + subject + ". " + instructions,
					editLink);
		}
	}

	private void remove(Pending target, long author) {
		if (target.kind() == Kind.AVATAR) {
			int changed = jdbc.sql("UPDATE app_users SET avatar_path = NULL WHERE id = ? AND avatar_path = ?")
					.params(target.profileId(), target.reference()).update();
			if (changed == 0) throw conflict();
			afterCommit(() -> avatars.delete(target.reference()));
			return;
		}
		long recipe = target.recipeId();
		if (target.kind() == Kind.RECIPE) {
			recipes.deleteRecipe(author, recipe);
			return;
		}
		String path = target.reference();
		int changed = jdbc.sql("""
				UPDATE recipes SET cover_image_path = '/dishly/home/removed.svg'
				WHERE id = ? AND cover_image_path = ?
				""").params(recipe, path).update();
		changed += jdbc.sql("DELETE FROM recipe_images WHERE recipe_id = ? AND image_path = ?")
				.params(recipe, path).update();
		changed += jdbc.sql("DELETE FROM recipe_step_images WHERE recipe_id = ? AND image_path = ?")
				.params(recipe, path).update();
		if (changed == 0) throw conflict();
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
