package com.dishly.service;

import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

import com.dishly.dto.NotificationEvent;

@Component
public class NotificationDelivery {
	private final SimpMessagingTemplate messaging;

	public NotificationDelivery(SimpMessagingTemplate messaging) {
		this.messaging = messaging;
	}

	@TransactionalEventListener
	public void send(NotificationService.Change change) {
		messaging.convertAndSendToUser(Long.toString(change.recipientId()), "/queue/notifications",
				new NotificationEvent(change.action(), change.notification()));
	}
}
