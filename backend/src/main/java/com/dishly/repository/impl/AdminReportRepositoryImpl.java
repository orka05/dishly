package com.dishly.repository.impl;

import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import com.dishly.dto.AdminReport;
import com.dishly.repository.AdminReportRepository;

@Repository
public class AdminReportRepositoryImpl implements AdminReportRepository {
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

	public AdminReportRepositoryImpl(JdbcClient jdbc) {
		this.jdbc = jdbc;
	}

	@Override
	public List<AdminReport> findAll() {
		return jdbc.sql(SELECT + " ORDER BY coalesce(c.decided_at, c.created_at) DESC, c.id DESC")
				.query(AdminReport.class).list();
	}

	@Override
	public Optional<AdminReport> findById(long id) {
		return jdbc.sql(SELECT + " AND c.id = ?").param(id).query(AdminReport.class).optional();
	}

	@Override
	public Optional<ClaimedReport> decide(long id, String status, long adminId, String rejectionReason,
			boolean contentRemoved) {
		return jdbc.sql("""
				UPDATE content_reports SET status = ?, decided_at = now(), decided_by = ?,
				       rejection_reason = ?, content_removed = ?
				WHERE id = ? AND status = 'NEW'
				RETURNING reporter_id, target_type AS kind, target_title AS title, recipe_id, profile_id,
				          target_ref AS reference
				""").params(status, adminId, rejectionReason, contentRemoved, id)
				.query(ClaimedReport.class).optional();
	}

	@Override
	public Optional<Long> lockProfile(long profileId, String avatarPath) {
		return jdbc.sql("SELECT id FROM app_users WHERE id = ? AND avatar_path = ? FOR UPDATE")
				.params(profileId, avatarPath).query(Long.class).optional();
	}

	@Override
	public Optional<Long> lockRecipeAuthor(long recipeId) {
		return jdbc.sql("SELECT author_id FROM recipes WHERE id = ? FOR UPDATE")
				.param(recipeId).query(Long.class).optional();
	}

	@Override
	public boolean clearAvatar(long profileId, String avatarPath) {
		return jdbc.sql("UPDATE app_users SET avatar_path = NULL WHERE id = ? AND avatar_path = ?")
				.params(profileId, avatarPath).update() > 0;
	}

	@Override
	public boolean removeRecipePhoto(long recipeId, String path) {
		int changed = jdbc.sql("""
				UPDATE recipes SET cover_image_path = '/dishly/home/removed.svg'
				WHERE id = ? AND cover_image_path = ?
				""").params(recipeId, path).update();
		changed += jdbc.sql("DELETE FROM recipe_images WHERE recipe_id = ? AND image_path = ?")
				.params(recipeId, path).update();
		changed += jdbc.sql("DELETE FROM recipe_step_images WHERE recipe_id = ? AND image_path = ?")
				.params(recipeId, path).update();
		return changed > 0;
	}
}
