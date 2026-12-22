package com.dishly.service;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import com.dishly.dto.Notification;

public interface NotificationService {

	/** Lists the recipient's notifications, newest first. */
	List<Notification> list(long recipientId);

	/** Marks the recipient's notification as read or unread. */
	Notification setRead(long recipientId, long id, boolean read);

	// Internal entry points for system events, including content reports and moderation decisions.
	void notifyUser(long recipientId, String type, String message, String link);

	void notifyAdmins(String type, String message, String link);

	/** Tells the author of a reviewed category suggestion about the decision. */
	void categoryDecision(UUID suggestionId);

	void scheduleShoppingReminder(long recipientId, String listKey, String message, String link, Instant due);

	void cancelShoppingReminder(long recipientId, String listKey);

	/** Delivers shopping reminders that are due. Runs periodically. */
	void deliverReminders();

	/** Reminds owners of pantry items that expire in seven days. Runs periodically. */
	void deliverIngredientExpiryReminders();

	/** Published after a notification is created or updated, so it can be pushed to the recipient. */
	record Change(long recipientId, String action, Notification notification) {}
}
