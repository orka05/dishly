package com.dishly.service.impl;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.dishly.dto.Notification;
import com.dishly.repository.NotificationRepository;
import com.dishly.repository.NotificationRepository.CreatedNotification;
import com.dishly.service.NotificationService;

@Service
@Transactional
public class NotificationServiceImpl implements NotificationService {
	private final NotificationRepository repository;
	private final ApplicationEventPublisher events;

	public NotificationServiceImpl(NotificationRepository repository, ApplicationEventPublisher events) {
		this.repository = repository;
		this.events = events;
	}

	@Override
	public List<Notification> list(long recipientId) {
		return repository.findAll(recipientId);
	}

	@Override
	public Notification setRead(long recipientId, long id, boolean read) {
		var item = repository.setRead(recipientId, id, read)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Notification not found."));
		events.publishEvent(new Change(recipientId, "UPDATED", item));
		return item;
	}

	@Override
	public void notifyUser(long recipientId, String type, String message, String link) {
		publishCreated(repository.insert(recipientId, type, message, link));
	}

	@Override
	public void notifyAdmins(String type, String message, String link) {
		publishCreated(repository.insertForAdmins(type, message, link));
	}

	@Override
	public void categoryDecision(UUID suggestionId) {
		publishCreated(repository.insertCategoryDecision(suggestionId));
	}

	@Override
	public void scheduleShoppingReminder(long recipientId, String listKey, String message, String link, Instant due) {
		repository.saveShoppingReminder(recipientId, listKey, message, link, due);
	}

	@Override
	public void cancelShoppingReminder(long recipientId, String listKey) {
		repository.deleteShoppingReminder(recipientId, listKey);
	}

	@Override
	@Scheduled(fixedDelay = 30000)
	public void deliverReminders() {
		publishCreated(repository.insertDueShoppingReminders());
	}

	@Override
	@Scheduled(fixedDelay = 60000)
	public void deliverIngredientExpiryReminders() {
		publishCreated(repository.insertIngredientExpiryReminders());
	}

	private void publishCreated(List<CreatedNotification> created) {
		for (var row : created) {
			events.publishEvent(new Change(row.recipientId(), "CREATED", row.notification()));
		}
	}
}