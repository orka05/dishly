package com.dishly.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import com.dishly.dto.AdminReport;
import com.dishly.dto.ReportDecision;
import com.dishly.service.AdminReportService;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/admin/reports")
public class AdminReportController {
	private final AdminReportService reports;

	public AdminReportController(AdminReportService reports) {
		this.reports = reports;
	}

	@GetMapping
	public List<AdminReport> list() {
		return reports.list();
	}

	@GetMapping("/{id}")
	public AdminReport get(@PathVariable long id) {
		return reports.get(id);
	}

	@PatchMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void decide(@AuthenticationPrincipal Jwt jwt, @PathVariable long id,
			@Valid @RequestBody ReportDecision decision) {
		reports.decide(Long.parseLong(jwt.getSubject()), id, decision);
	}
}
