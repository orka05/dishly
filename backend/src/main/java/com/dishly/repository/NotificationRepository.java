package com.dishly.repository;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.dishly.dto.Notification;

public interface NotificationRepository {

	/** Lists the recipient's notifications, newest first. */
	List<Notification> findAll(long recipientId);

	Optional<Notification> setRead(long recipientId, long id, boolean read);

	List<CreatedNotification> insert(long recipientId, String type, String message, String link);

	/** Creates the same notification for every administrator. */
	List<CreatedNotification> insertForAdmins(String type, String message, String link);

	/** Tells the author of a reviewed category suggestion about the decision. */
	List<CreatedNotification> insertCategoryDecision(UUID suggestionId);

	/** Creates or reschedules the reminder for a shopping list. */
	void saveShoppingReminder(long recipientId, String listKey, String message, String link, Instant due);

	void deleteShoppingReminder(long recipientId, String listKey);

	/** Turns due shopping reminders into notifications and removes them. */
	List<CreatedNotification> insertDueShoppingReminders();

	/** Notifies owners of pantry items that expire in exactly seven days, once per item and date. */
	List<CreatedNotification> insertIngredientExpiryReminders();

	record CreatedNotification(long recipientId, long id, String type, String message, String link,
			OffsetDateTime createdAt, boolean read) {
		public Notification notification() {
			return new Notification(id, type, message, link, createdAt, read);
		}
	}
}
