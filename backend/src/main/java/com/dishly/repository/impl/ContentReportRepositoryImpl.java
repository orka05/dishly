package com.dishly.repository.impl;

import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import com.dishly.dto.ContentReport;
import com.dishly.dto.ReportKind;
import com.dishly.dto.ReportTarget;
import com.dishly.repository.ContentReportRepository;

@Repository
public class ContentReportRepositoryImpl implements ContentReportRepository {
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

	public ContentReportRepositoryImpl(JdbcClient jdbc) {
		this.jdbc = jdbc;
	}

	@Override
	public List<ReportTarget> findTargets(long recipeId) {
		return jdbc.sql(TARGETS + " ORDER BY kind DESC, reference").param("recipe", recipeId)
				.query(ReportTarget.class).list();
	}

	@Override
	public List<ContentReport> findByReporter(long reporterId) {
		return jdbc.sql("SELECT " + FIELDS + """
				FROM content_reports WHERE reporter_id = :user ORDER BY created_at DESC, id DESC
				""").param("user", reporterId).query(ContentReport.class).list();
	}

	@Override
	public Optional<ContentReport> insert(long reporterId, long recipeId, ReportKind kind, String reference,
			String reason) {
		return jdbc.sql("WITH targets AS (" + TARGETS + """
				)
				INSERT INTO content_reports (reporter_id, recipe_id, target_title, target_type, target_ref, reason)
				SELECT :user, r.id, r.title, t.kind, t.reference, :reason
				FROM recipes r CROSS JOIN targets t
				WHERE r.id = :recipe AND r.author_id <> :user
				  AND t.kind = :kind AND t.reference = :reference
				RETURNING
				""" + FIELDS)
				.param("recipe", recipeId).param("user", reporterId)
				.param("kind", kind.name()).param("reference", reference)
				.param("reason", reason).query(ContentReport.class).optional();
	}

	@Override
	public Optional<ContentReport> insertAvatar(long reporterId, String username, String avatarPath,
			String reason) {
		return jdbc.sql("""
				INSERT INTO content_reports (reporter_id, profile_id, target_title, target_type, target_ref, reason)
				SELECT :user, id, username, 'AVATAR', avatar_path, :reason FROM app_users
				WHERE id <> :user AND username = :username AND role = 'USER' AND activated_at IS NOT NULL
				  AND avatar_path IS NOT NULL
				  AND btrim(avatar_path) <> '' AND avatar_path = :path
				RETURNING
				""" + FIELDS)
				.param("user", reporterId).param("username", username)
				.param("path", avatarPath).param("reason", reason).query(ContentReport.class).optional();
	}

	@Override
	public Optional<ContentReport> withdraw(long reporterId, long id) {
		return jdbc.sql("""
				UPDATE content_reports SET status = 'WITHDRAWN'
				WHERE id = :id AND reporter_id = :user AND status = 'NEW'
				RETURNING
				""" + FIELDS).param("id", id).param("user", reporterId).query(ContentReport.class).optional();
	}
}
