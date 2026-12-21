package com.dishly.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.dishly.service.ContentReportService.Kind;
import com.dishly.service.ContentReportService.Submission;

@SpringBootTest
@Transactional
class ContentReportTests {
	@Autowired
	private JdbcClient jdbc;
	@Autowired
	private ContentReportService reports;

	@Test
	void onlyReporterCanListAndWithdrawNewReports() {
		long owner = createUser();
		long author = createUser();
		long recipe = createRecipe(author);
		var targets = reports.targets(recipe);
		assertThat(targets).extracting(t -> t.kind()).containsExactlyInAnyOrder(Kind.values());
		for (var target : targets) {
			var report = reports.create(owner, new Submission(recipe, target.kind(), target.reference(), " reason "));
			assertThat(report.reason()).isEqualTo("reason");
			assertThat(report.status()).isEqualTo("NEW");
			assertThat(reports.list(owner)).contains(report);
			assertThat(reports.list(author)).isEmpty();
			assertThatThrownBy(() -> reports.withdraw(author, report.id())).isInstanceOf(ResponseStatusException.class);
			assertThat(reports.withdraw(owner, report.id()).status()).isEqualTo("WITHDRAWN");
			assertThatThrownBy(() -> reports.withdraw(owner, report.id())).isInstanceOf(ResponseStatusException.class);
		}
	}

	@Test
	void rejectsUnknownPhotosAndWithdrawalAfterDecision() {
		long owner = createUser();
		long recipe = createRecipe(createUser());
		assertThatThrownBy(() -> reports.create(owner, new Submission(recipe, Kind.PHOTO, "other.jpg", "reason")))
				.isInstanceOf(ResponseStatusException.class);
		for (String status : new String[] {"ACCEPTED", "REJECTED"}) {
			var report = reports.create(owner, new Submission(recipe, Kind.PHOTO, "test.jpg", "reason"));
			jdbc.sql("UPDATE content_reports SET status = ? WHERE id = ?").params(status, report.id()).update();
			assertThatThrownBy(() -> reports.withdraw(owner, report.id())).isInstanceOf(ResponseStatusException.class);
		}
	}

	private long createRecipe(long authorId) {
		return jdbc.sql("""
				INSERT INTO recipes (author_id, title, meal_type_code, dish_type_code, diet_type_code,
				    servings, total_minutes, cover_image_path)
				VALUES (:author, 'Test recipe',
				    (SELECT min(code) FROM meal_types),
				    (SELECT min(code) FROM dish_types),
				    (SELECT min(code) FROM diet_types), 1, 10, 'test.jpg')
				RETURNING id
				""").param("author", authorId).query(Long.class).single();
	}

	private long createUser() {
		var username = "report-test-" + UUID.randomUUID();
		return jdbc.sql("""
				INSERT INTO app_users (username, email, password_hash, activated_at)
				VALUES (:username, :email, 'test-hash', now())
				RETURNING id
				""").param("username", username).param("email", username + "@example.test")
				.query(Long.class).single();
	}
}
