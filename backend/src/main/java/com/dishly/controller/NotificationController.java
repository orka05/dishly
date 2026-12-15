package com.dishly.controller;

import java.util.List;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import com.dishly.dto.Notification;
import com.dishly.service.NotificationService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {
	private final NotificationService notifications;

	public NotificationController(NotificationService notifications) {
		this.notifications = notifications;
	}

	@GetMapping
	public List<Notification> list(@AuthenticationPrincipal Jwt jwt) {
		return notifications.list(Long.parseLong(jwt.getSubject()));
	}

	@PatchMapping("/{id}")
	public Notification update(@AuthenticationPrincipal Jwt jwt, @PathVariable long id,
			@Valid @RequestBody ReadStatus status) {
		return notifications.setRead(Long.parseLong(jwt.getSubject()), id, status.read());
	}

	public record ReadStatus(@NotNull Boolean read) {}
}
