package com.dishly.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import com.dishly.service.AdminReportService;
import com.dishly.service.AdminReportService.Decision;
import com.dishly.service.AdminReportService.Report;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/admin/reports")
public class AdminReportController {
	private final AdminReportService reports;

	public AdminReportController(AdminReportService reports) {
		this.reports = reports;
	}

	@GetMapping
	public List<Report> list() {
		return reports.list();
	}

	@GetMapping("/{id}")
	public Report get(@PathVariable long id) {
		return reports.get(id);
	}

	@PatchMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void decide(@AuthenticationPrincipal Jwt jwt, @PathVariable long id, @Valid @RequestBody Decision decision) {
		reports.decide(Long.parseLong(jwt.getSubject()), id, decision);
	}
}
