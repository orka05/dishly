package com.dishly.service;

import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

import com.dishly.dto.Notification;

@Component
public class NotificationDelivery {
	private final SimpMessagingTemplate messaging;

	public NotificationDelivery(SimpMessagingTemplate messaging) {
		this.messaging = messaging;
	}

	public record Event(String action, Notification notification) {}

	@TransactionalEventListener
	public void send(NotificationService.Change change) {
		messaging.convertAndSendToUser(Long.toString(change.recipientId()), "/queue/notifications",
				new Event(change.action(), change.notification()));
	}
}
