package com.dishly.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import com.dishly.service.ContentReportService;
import com.dishly.service.ContentReportService.*;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/users/me/reports")
public class ContentReportController {
	private final ContentReportService reports;

	public ContentReportController(ContentReportService reports) {
		this.reports = reports;
	}

	@GetMapping("/targets/{recipeId}")
	public List<Target> targets(@PathVariable long recipeId) {
		return reports.targets(recipeId);
	}

	@GetMapping
	public List<Report> list(@AuthenticationPrincipal Jwt jwt) {
		return reports.list(Long.parseLong(jwt.getSubject()));
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public Report create(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody Submission request) {
		return reports.create(Long.parseLong(jwt.getSubject()), request);
	}

	@PostMapping("/avatar")
	@ResponseStatus(HttpStatus.CREATED)
	public Report reportAvatar(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody AvatarSubmission request) {
		return reports.reportAvatar(Long.parseLong(jwt.getSubject()), request);
	}

	@PatchMapping("/{id}/withdraw")
	public Report withdraw(@AuthenticationPrincipal Jwt jwt, @PathVariable long id) {
		return reports.withdraw(Long.parseLong(jwt.getSubject()), id);
	}
}
