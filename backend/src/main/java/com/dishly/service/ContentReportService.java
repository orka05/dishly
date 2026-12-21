package com.dishly.service;

import java.time.OffsetDateTime;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

@Service
public class ContentReportService {
	public enum Kind { RECIPE, PHOTO, AVATAR }
	public record AvatarSubmission(@NotBlank String username, @NotBlank String reference, @NotBlank String reason) {}
	public record Target(Kind kind, String reference) {}
	public record Submission(@Positive long recipeId, @NotNull Kind kind, @NotBlank String reference,
			@NotBlank String reason) {}
	public record Report(long id, Long recipeId, String targetTitle, Kind kind, String reference,
			String reason, OffsetDateTime createdAt, String status) {}

	private static final String FIELDS = """
			id, recipe_id, target_title, target_type AS kind, target_ref AS reference,
			reason, created_at, status
			""";
	// Shared by the picker and INSERT so a stale or unrelated target cannot be submitted.
	private static final String TARGETS = """
			SELECT 'RECIPE' AS kind, id::text AS reference
			FROM recipes WHERE id = :recipe
			UNION
			SELECT 'PHOTO', cover_image_path FROM recipes WHERE id = :recipe
			    AND cover_image_path <> '/dishly/home/removed.svg'
			UNION
			SELECT 'PHOTO', image_path FROM recipe_images WHERE recipe_id = :recipe
			UNION
			SELECT 'PHOTO', image_path FROM recipe_step_images WHERE recipe_id = :recipe
			""";

	private final JdbcClient jdbc;
	private final NotificationService notifications;

	public ContentReportService(JdbcClient jdbc, NotificationService notifications) {
		this.jdbc = jdbc;
		this.notifications = notifications;
	}

	public List<Target> targets(long recipeId) {
		return jdbc.sql(TARGETS + " ORDER BY kind DESC, reference").param("recipe", recipeId)
				.query(Target.class).list();
	}

	public List<Report> list(long userId) {
		return jdbc.sql("SELECT " + FIELDS + """
				FROM content_reports WHERE reporter_id = :user ORDER BY created_at DESC, id DESC
				""").param("user", userId).query(Report.class).list();
	}

	@Transactional
	public Report create(long userId, Submission request) {
		Report report = jdbc.sql("WITH targets AS (" + TARGETS + """
				)
				INSERT INTO content_reports (reporter_id, recipe_id, target_title, target_type, target_ref, reason)
				SELECT :user, r.id, r.title, t.kind, t.reference, :reason
				FROM recipes r CROSS JOIN targets t
				WHERE r.id = :recipe AND r.author_id <> :user
				  AND t.kind = :kind AND t.reference = :reference
				RETURNING
				""" + FIELDS)
				.param("recipe", request.recipeId()).param("user", userId)
				.param("kind", request.kind().name()).param("reference", request.reference())
				.param("reason", request.reason().strip()).query(Report.class).optional()
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Content unavailable."));
		notifyAdmins(report);
		return report;
	}

	@Transactional
	public Report reportAvatar(long userId, AvatarSubmission request) {
		Report report = jdbc.sql("""
				INSERT INTO content_reports (reporter_id, profile_id, target_title, target_type, target_ref, reason)
				SELECT :user, id, username, 'AVATAR', avatar_path, :reason FROM app_users
				WHERE id <> :user AND username = :username AND role = 'USER' AND activated_at IS NOT NULL
				  AND avatar_path IS NOT NULL
				  AND btrim(avatar_path) <> '' AND concat(:prefix, avatar_path) = :reference
				RETURNING
				""" + FIELDS)
				.param("user", userId).param("username", request.username())
				.param("prefix", ProfileService.AVATAR_URL_PREFIX).param("reference", request.reference())
				.param("reason", request.reason().strip()).query(Report.class).optional()
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Profile photo unavailable."));
		notifyAdmins(report);
		return report;
	}

	private void notifyAdmins(Report report) {
		String subject = switch (report.kind()) {
			case RECIPE -> "recipe";
			case PHOTO -> "recipe photo";
			case AVATAR -> "profile photo";
		};
		notifications.notifyAdmins("NEW_REPORT", "New " + subject + " report for “" + report.targetTitle() + "”.",
				"/admin?report=" + report.id());
	}

	public Report withdraw(long userId, long id) {
		return jdbc.sql("""
				UPDATE content_reports SET status = 'WITHDRAWN'
				WHERE id = :id AND reporter_id = :user AND status = 'NEW'
				RETURNING
				""" + FIELDS).param("id", id).param("user", userId).query(Report.class).optional()
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No pending report."));
	}
}
