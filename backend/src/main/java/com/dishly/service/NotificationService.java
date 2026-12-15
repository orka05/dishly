package com.dishly.service;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.dishly.dto.Notification;

@Service
@Transactional
public class NotificationService {
	private static final String FIELDS = "id, type, message, link, created_at, is_read AS read";
	private static final String RETURNING = " RETURNING recipient_id, " + FIELDS;
	private final JdbcClient jdbc;
	private final ApplicationEventPublisher events;

	public NotificationService(JdbcClient jdbc, ApplicationEventPublisher events) {
		this.jdbc = jdbc;
		this.events = events;
	}

	public record Change(long recipientId, String action, Notification notification) {}

	private record Delivery(long recipientId, long id, String type, String message, String link,
			OffsetDateTime createdAt, boolean read) {
		Notification notification() {
			return new Notification(id, type, message, link, createdAt, read);
		}
	}

	public List<Notification> list(long recipient) {
		return jdbc.sql("SELECT " + FIELDS + " FROM notifications WHERE recipient_id = ?"
				+ " ORDER BY created_at DESC, id DESC").param(recipient).query(Notification.class).list();
	}

	public Notification setRead(long recipient, long id, boolean read) {
		var item = jdbc.sql("""
				UPDATE notifications SET is_read = ?
				WHERE recipient_id = ? AND id = ?
				RETURNING
				""" + FIELDS).params(read, recipient, id).query(Notification.class).optional()
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Notification not found."));
		events.publishEvent(new Change(recipient, "UPDATED", item));
		return item;
	}

	// Internal entry points for system events, including content reports and moderation decisions.
	public void notifyUser(long recipient, String type, String message, String link) {
		create(jdbc.sql("""
				INSERT INTO notifications (recipient_id, type, message, link)
				VALUES (?, ?, ?, ?)
				""" + RETURNING).params(recipient, type, message, link));
	}

	public void notifyAdmins(String type, String message, String link) {
		create(jdbc.sql("""
				INSERT INTO notifications (recipient_id, type, message, link)
				SELECT id, ?, ?, ? FROM app_users WHERE role = 'ADMIN'
				""" + RETURNING).params(type, message, link));
	}

	public void categoryDecision(UUID id) {
		create(jdbc.sql("""
				INSERT INTO notifications (recipient_id, type, message)
				SELECT suggested_by, 'CATEGORY_DECISION',
				       'Your category suggestion "' || name || '" was ' ||
				       CASE WHEN status = 'ACCEPTED' THEN 'approved as "' || approved_name || '".'
				            ELSE 'rejected.' END
				FROM ingredient_category_suggestions
				WHERE id = ? AND suggested_by IS NOT NULL AND status <> 'PENDING'
				""" + RETURNING).param(id));
	}

	public void scheduleShoppingReminder(long recipient, String listKey, String message, String link, Instant due) {
		jdbc.sql("""
				INSERT INTO shopping_reminders (recipient_id, list_key, message, link, due_at)
				VALUES (?, ?, ?, ?, ?)
				ON CONFLICT (recipient_id, list_key) DO UPDATE
				SET message = excluded.message, link = excluded.link, due_at = excluded.due_at
				""").params(recipient, listKey, message, link, java.sql.Timestamp.from(due)).update();
	}

	public void cancelShoppingReminder(long recipient, String listKey) {
		jdbc.sql("DELETE FROM shopping_reminders WHERE recipient_id = ? AND list_key = ?")
				.params(recipient, listKey).update();
	}

	@Scheduled(fixedDelay = 30000)
	public void deliverReminders() {
		create(jdbc.sql("""
				WITH due AS (DELETE FROM shopping_reminders WHERE due_at <= now() RETURNING *)
				INSERT INTO notifications (recipient_id, type, message, link)
				SELECT recipient_id, 'SHOPPING_REMINDER', message, link FROM due
				""" + RETURNING));
	}

	@Scheduled(fixedDelay = 60000)
	public void deliverIngredientExpiryReminders() {
		create(jdbc.sql("""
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

	private void create(JdbcClient.StatementSpec insert) {
		for (var row : insert.query(Delivery.class).list()) {
			events.publishEvent(new Change(row.recipientId(), "CREATED", row.notification()));
		}
	}
}
