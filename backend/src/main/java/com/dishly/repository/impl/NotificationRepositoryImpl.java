package com.dishly.repository.impl;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import com.dishly.dto.Notification;
import com.dishly.repository.NotificationRepository;

@Repository
public class NotificationRepositoryImpl implements NotificationRepository {
	private static final String FIELDS = "id, type, message, link, created_at, is_read AS read";
	private static final String RETURNING = " RETURNING recipient_id, " + FIELDS;

	private final JdbcClient jdbc;

	public NotificationRepositoryImpl(JdbcClient jdbc) {
		this.jdbc = jdbc;
	}

	@Override
	public List<Notification> findAll(long recipientId) {
		return jdbc.sql("SELECT " + FIELDS + " FROM notifications WHERE recipient_id = ?"
				+ " ORDER BY created_at DESC, id DESC").param(recipientId).query(Notification.class).list();
	}

	@Override
	public Optional<Notification> setRead(long recipientId, long id, boolean read) {
		return jdbc.sql("""
				UPDATE notifications SET is_read = ?
				WHERE recipient_id = ? AND id = ?
				RETURNING
				""" + FIELDS).params(read, recipientId, id).query(Notification.class).optional();
	}

	@Override
	public List<CreatedNotification> insert(long recipientId, String type, String message, String link) {
		return created(jdbc.sql("""
				INSERT INTO notifications (recipient_id, type, message, link)
				VALUES (?, ?, ?, ?)
				""" + RETURNING).params(recipientId, type, message, link));
	}

	@Override
	public List<CreatedNotification> insertForAdmins(String type, String message, String link) {
		return created(jdbc.sql("""
				INSERT INTO notifications (recipient_id, type, message, link)
				SELECT id, ?, ?, ? FROM app_users WHERE role = 'ADMIN'
				""" + RETURNING).params(type, message, link));
	}

	@Override
	public List<CreatedNotification> insertCategoryDecision(UUID suggestionId) {
		return created(jdbc.sql("""
				INSERT INTO notifications (recipient_id, type, message)
				SELECT suggested_by, 'CATEGORY_DECISION',
				       'Your category suggestion "' || name || '" was ' ||
				       CASE WHEN status = 'ACCEPTED' THEN 'approved as "' || approved_name || '".'
				            ELSE 'rejected.' END
				FROM ingredient_category_suggestions
				WHERE id = ? AND suggested_by IS NOT NULL AND status <> 'PENDING'
				""" + RETURNING).param(suggestionId));
	}

	@Override
	public void saveShoppingReminder(long recipientId, String listKey, String message, String link, Instant due) {
		jdbc.sql("""
				INSERT INTO shopping_reminders (recipient_id, list_key, message, link, due_at)
				VALUES (?, ?, ?, ?, ?)
				ON CONFLICT (recipient_id, list_key) DO UPDATE
				SET message = excluded.message, link = excluded.link, due_at = excluded.due_at
				""").params(recipientId, listKey, message, link, Timestamp.from(due)).update();
	}

	@Override
	public void deleteShoppingReminder(long recipientId, String listKey) {
		jdbc.sql("DELETE FROM shopping_reminders WHERE recipient_id = ? AND list_key = ?")
				.params(recipientId, listKey).update();
	}

	@Override
	public List<CreatedNotification> insertDueShoppingReminders() {
		return created(jdbc.sql("""
				WITH due AS (DELETE FROM shopping_reminders WHERE due_at <= now() RETURNING *)
				INSERT INTO notifications (recipient_id, type, message, link)
				SELECT recipient_id, 'SHOPPING_REMINDER', message, link FROM due
				""" + RETURNING));
	}

	@Override
	public List<CreatedNotification> insertIngredientExpiryReminders() {
		return created(jdbc.sql("""
				INSERT INTO notifications (recipient_id, type, message, link, expiry_ingredient_id, expires_on)
				SELECT entry.user_id, 'INGREDIENT_EXPIRY',
				       ingredient.name || ' expires on ' || to_char(entry.expires_on, 'YYYY-MM-DD') || '.',
				       '/my-ingredients', entry.ingredient_id, entry.expires_on
				FROM user_ingredients entry
				JOIN ingredients ingredient ON ingredient.id = entry.ingredient_id
				WHERE entry.expires_on = CURRENT_DATE + 7
				ON CONFLICT (recipient_id, expiry_ingredient_id, expires_on)
				    WHERE type = 'INGREDIENT_EXPIRY' DO NOTHING
				""" + RETURNING));
	}

	private static List<CreatedNotification> created(JdbcClient.StatementSpec insert) {
		return insert.query(CreatedNotification.class).list();
	}
}
