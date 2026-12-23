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

import com.dishly.dto.AvatarReportSubmission;
import com.dishly.dto.ReportDecision;
import com.dishly.dto.ReportDecision.Outcome;
import com.dishly.dto.ReportKind;
import com.dishly.dto.ReportSubmission;

@SpringBootTest
@Transactional
class ContentReportTests {
	@Autowired
	private JdbcClient jdbc;
	@Autowired
	private ContentReportService reports;
	@Autowired
	private AdminReportService moderation;

	private long createAdmin() {
		long id = createUser();
		jdbc.sql("UPDATE app_users SET role = 'ADMIN' WHERE id = ?").param(id).update();
		return id;
	}

	@Test
	void eachNewReportNotifiesAllAdminsOnceWithItsOwnLink() {
		long firstAdmin = createAdmin();
		long secondAdmin = createAdmin();
		long owner = createUser();
		long reporter = createUser();
		long recipe = createRecipe(owner);
		String name = jdbc.sql("UPDATE app_users SET avatar_path = 'avatar.png' WHERE id = ? RETURNING username")
				.param(owner).query(String.class).single();
		var recipeReport = reports.create(reporter, new ReportSubmission(recipe, ReportKind.RECIPE, Long.toString(recipe), "Spam"));
		var photoReport = reports.create(reporter, new ReportSubmission(recipe, ReportKind.PHOTO, "test.jpg", "Spam"));
		var avatarReport = reports.reportAvatar(reporter,
				new AvatarReportSubmission(name, "/api/users/avatars/avatar.png", "Spam"));
		assertThatThrownBy(() -> reports.create(owner, new ReportSubmission(recipe, ReportKind.PHOTO, "test.jpg", "Spam")))
				.isInstanceOf(ResponseStatusException.class);
		for (long admin : new long[] { firstAdmin, secondAdmin }) {
			assertThat(jdbc.sql("""
					SELECT link FROM notifications
					WHERE recipient_id = ? AND type = 'NEW_REPORT' AND NOT is_read ORDER BY id
					""").param(admin).query(String.class).list())
					.containsExactly("/admin?report=" + recipeReport.id(), "/admin?report=" + photoReport.id(),
							"/admin?report=" + avatarReport.id());
			assertThat(messages(admin)).hasSize(3);
		}
		assertThat(messages(owner)).isEmpty();
		assertThat(messages(reporter)).isEmpty();
	}

	@Test
	void rejectionRequiresReasonAndNotifiesReporterOnlyOnce() {
		long admin = createAdmin();
		long reporter = createUser();
		long owner = createUser();
		long recipe = createRecipe(owner);
		long id = reports.create(reporter, new ReportSubmission(recipe, ReportKind.RECIPE, Long.toString(recipe), "Spam")).id();
		assertThat(moderation.list()).contains(moderation.get(id));
		assertThatThrownBy(() -> moderation.decide(admin, id, new ReportDecision(Outcome.REJECTED, " ", false)))
				.isInstanceOf(ResponseStatusException.class);
		assertThatThrownBy(() -> moderation.decide(admin, id, new ReportDecision(Outcome.REJECTED, "reason", true)))
				.isInstanceOf(ResponseStatusException.class);
		moderation.decide(admin, id, new ReportDecision(Outcome.REJECTED, "No spam", false));
		assertThat(moderation.get(id).rejectionReason()).isEqualTo("No spam");
		assertThat(reports.list(reporter).getFirst().status()).isEqualTo("REJECTED");
		assertThatThrownBy(() -> moderation.decide(admin, id, new ReportDecision(Outcome.ACCEPTED, null, true)))
				.isInstanceOf(ResponseStatusException.class);
		assertThat(jdbc.sql("SELECT message FROM notifications WHERE recipient_id = ? AND link = ?")
				.params(reporter, "/profile?tab=reports&report=" + id).query(String.class).single()).contains("No spam");
		assertThat(messages(owner)).isEmpty();
	}

	private java.util.List<String> messages(long recipient) {
		return jdbc.sql("SELECT message FROM notifications WHERE recipient_id = ? ORDER BY id")
				.param(recipient).query(String.class).list();
	}

	@Test
	void acceptingPhotoLeavesRecipeAndAcceptingRecipeRemovesIt() {
		long admin = createAdmin();
		long reporter = createUser();
		long owner = createUser();
		long recipe = createRecipe(owner);
		var accept = new ReportDecision(Outcome.ACCEPTED, null, true);
		long photo = reports.create(reporter, new ReportSubmission(recipe, ReportKind.PHOTO, "test.jpg", "Spam")).id();
		moderation.decide(admin, photo, accept);
		assertThat(moderation.get(photo).image()).isNull();
		assertThat(moderation.get(photo).contentRemoved()).isTrue();
		assertThat(reports.targets(recipe)).extracting(t -> t.kind()).containsExactly(ReportKind.RECIPE);
		long id = reports.create(reporter, new ReportSubmission(recipe, ReportKind.RECIPE, Long.toString(recipe), "Spam")).id();
		moderation.decide(admin, id, accept);
		assertThat(moderation.get(id).recipeId()).isNull();
		assertThat(reports.targets(recipe)).isEmpty();
		assertThat(jdbc.sql("SELECT count(*) FROM notifications WHERE recipient_id = ? AND type = 'REPORT_DECISION'")
				.param(reporter).query(Integer.class).single()).isEqualTo(2);
		assertThat(messages(owner)).hasSize(2);
		assertThat(messages(owner).getFirst()).contains("removed the photo", "Test recipe");
		assertThat(messages(owner).getLast()).contains("removed your recipe", "Test recipe");
	}

	@Test
	void withdrawnReportsAreExcludedAndAcceptanceCanKeepContent() {
		long admin = createAdmin();
		long reporter = createUser();
		long owner = createUser();
		long recipe = createRecipe(owner);
		var request = new ReportSubmission(recipe, ReportKind.PHOTO, "test.jpg", "Spam");
		long withdrawn = reports.create(reporter, request).id();
		reports.withdraw(reporter, withdrawn);
		assertThat(moderation.list()).noneMatch(item -> item.id() == withdrawn);
		assertThatThrownBy(() -> moderation.decide(admin, withdrawn, new ReportDecision(Outcome.ACCEPTED, null, true)))
				.isInstanceOf(ResponseStatusException.class);
		long id = reports.create(reporter, request).id();
		moderation.decide(admin, id, new ReportDecision(Outcome.ACCEPTED, "Replace the photo.", false));
		assertThat(moderation.get(id).image()).isEqualTo("test.jpg");
		assertThat(moderation.get(id).status()).isEqualTo("ACCEPTED");
		assertThat(messages(owner)).singleElement().asString().contains("Replace the photo.");
		assertThat(messages(reporter)).singleElement().asString().contains("accepted").doesNotContain("Replace");
		assertThat(jdbc.sql("SELECT link FROM notifications WHERE recipient_id = ? AND type = 'CONTENT_CORRECTION'")
				.param(owner).query(String.class).single()).isEqualTo("/recipes/" + recipe + "/edit");
	}

	@Test
	void acceptingWithoutRemovalRequiresInstructions() {
		long owner = createUser();
		long reporter = createUser();
		long recipe = createRecipe(owner);
		long id = reports.create(reporter, new ReportSubmission(recipe, ReportKind.RECIPE, Long.toString(recipe), "Spam")).id();
		long admin = createAdmin();
		assertThatThrownBy(() -> moderation.decide(admin, id, new ReportDecision(Outcome.ACCEPTED, "   ", false)))
				.isInstanceOf(ResponseStatusException.class);
		assertThat(messages(owner)).isEmpty();
		assertThat(messages(reporter)).isEmpty();
	}

	@Test
	void avatarRemovalTargetsOnlyTheReportedVersion() {
		long admin = createAdmin();
		long reporter = createUser();
		long owner = createUser();
		String name = jdbc.sql("UPDATE app_users SET avatar_path = 'old.png' WHERE id = ? RETURNING username")
				.param(owner).query(String.class).single();
		var accept = new ReportDecision(Outcome.ACCEPTED, null, true);
		long old = reports.reportAvatar(reporter,
				new AvatarReportSubmission(name, "/api/users/avatars/old.png", "Spam")).id();
		jdbc.sql("UPDATE app_users SET avatar_path = 'current.png' WHERE id = ?").param(owner).update();
		assertThatThrownBy(() -> moderation.decide(admin, old, accept)).isInstanceOf(ResponseStatusException.class);
		assertThat(messages(owner)).isEmpty();
		long warning = reports.reportAvatar(reporter,
				new AvatarReportSubmission(name, "/api/users/avatars/current.png", "Spam")).id();
		moderation.decide(admin, warning, new ReportDecision(Outcome.ACCEPTED, "Choose another photo.", false));
		assertThat(messages(owner)).singleElement().asString().contains("profile photo", "Choose another photo.");
		long id = reports.reportAvatar(reporter,
				new AvatarReportSubmission(name, "/api/users/avatars/current.png", "Spam")).id();
		moderation.decide(admin, id, accept);
		assertThat(moderation.get(id).image()).isNull();
		assertThat(messages(owner).getLast()).contains("removed your profile photo");
		assertThat(jdbc.sql("SELECT avatar_path IS NULL FROM app_users WHERE id = ?").param(owner)
				.query(Boolean.class).single()).isTrue();
	}

	@Test
	void authorCannotReportOwnRecipeOrPhotos() {
		long author = createUser();
		long recipe = createRecipe(author);
		jdbc.sql("INSERT INTO recipe_images (recipe_id, position, image_path) VALUES (?, 1, 'extra.jpg')")
				.param(recipe).update();
		var targets = reports.targets(recipe);
		assertThat(targets).hasSize(3);
		for (var target : targets) {
			var request = new ReportSubmission(recipe, target.kind(), target.reference(), "Spam");
			assertThatThrownBy(() -> reports.create(author, request)).isInstanceOf(ResponseStatusException.class);
		}
		assertThat(reports.list(author)).isEmpty();
	}

	@Test
	void onlyReporterCanListAndWithdrawNewReports() {
		long owner = createUser();
		long author = createUser();
		long recipe = createRecipe(author);
		var targets = reports.targets(recipe);
		assertThat(targets).extracting(t -> t.kind()).containsExactlyInAnyOrder(ReportKind.RECIPE, ReportKind.PHOTO);
		for (var target : targets) {
			var report = reports.create(owner, new ReportSubmission(recipe, target.kind(), target.reference(), " reason "));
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
		assertThatThrownBy(() -> reports.create(owner, new ReportSubmission(recipe, ReportKind.PHOTO, "other.jpg", "reason")))
				.isInstanceOf(ResponseStatusException.class);
		for (String status : new String[] {"ACCEPTED", "REJECTED"}) {
			var report = reports.create(owner, new ReportSubmission(recipe, ReportKind.PHOTO, "test.jpg", "reason"));
			jdbc.sql("UPDATE content_reports SET status = ? WHERE id = ?").params(status, report.id()).update();
			assertThatThrownBy(() -> reports.withdraw(owner, report.id())).isInstanceOf(ResponseStatusException.class);
		}
	}

	@Test
	void onlyCurrentPhotosOfOtherProfilesCanBeReported() {
		long owner = createUser();
		long reporter = createUser();
		String name = jdbc.sql("SELECT username FROM app_users WHERE id = ?").param(owner).query(String.class).single();
		var request = new AvatarReportSubmission(name, "/api/users/avatars/test.png", "Spam");
		assertThatThrownBy(() -> reports.reportAvatar(reporter, request)).isInstanceOf(ResponseStatusException.class);
		jdbc.sql("UPDATE app_users SET avatar_path = 'test.png' WHERE id = ?").param(owner).update();
		assertThatThrownBy(() -> reports.reportAvatar(owner, request)).isInstanceOf(ResponseStatusException.class);
		var report = reports.reportAvatar(reporter, request);
		assertThat(report.kind()).isEqualTo(ReportKind.AVATAR);
		assertThat(report.targetTitle()).isEqualTo(name);
		assertThat(reports.list(reporter)).containsExactly(report);
		jdbc.sql("UPDATE app_users SET avatar_path = 'new.png' WHERE id = ?").param(owner).update();
		assertThatThrownBy(() -> reports.reportAvatar(reporter, request)).isInstanceOf(ResponseStatusException.class);
		assertThat(reports.withdraw(reporter, report.id()).status()).isEqualTo("WITHDRAWN");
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
