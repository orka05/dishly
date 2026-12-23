package com.dishly.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import java.net.URI;
import java.net.http.*;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.*;

import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.messaging.simp.user.SimpUserRegistry;
import org.springframework.transaction.annotation.Transactional;

import com.dishly.model.AppUser;
import com.dishly.repository.AppUserRepository;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class NotificationTests {
	@Autowired NotificationService notifications;
	@Autowired CategorySuggestionService suggestions;
	@Autowired AppUserRepository users;
	@Autowired JwtService tokens;
	@Autowired JdbcClient jdbc;
	@Autowired SimpUserRegistry registry;
	@LocalServerPort int port;
	private final HttpClient client = HttpClient.newHttpClient();
	private AppUser owner;

	@BeforeEach
	void createOwner() {
		String name = UUID.randomUUID().toString();
		owner = users.save(new AppUser(name, name + "@example.com", "unused"));
	}

	@AfterEach
	void cleanup() {
		users.delete(owner);
		client.close();
	}

	@Test
	void privateChannelAndReadStatus() throws Exception {
		var frames = new LinkedBlockingQueue<String>();
		var socket = client.newWebSocketBuilder().subprotocols("v12.stomp")
				.buildAsync(URI.create("ws://localhost:" + port + "/ws/notifications"), new WebSocket.Listener() {
					@Override
					public CompletionStage<?> onText(WebSocket ws, CharSequence data, boolean last) {
						frames.add(data.toString());
						ws.request(1);
						return null;
					}
				}).get(5, TimeUnit.SECONDS);
		try {
			String token = tokens.issue(owner).value();
			socket.sendText("CONNECT\naccept-version:1.2\nhost:localhost\nAuthorization:Bearer " + token + "\n\n\0", true).join();
			assertThat(frames.poll(5, TimeUnit.SECONDS)).startsWith("CONNECTED");
			socket.sendText("SUBSCRIBE\nid:1\ndestination:/user/queue/notifications\n\n\0", true).join();
			await().until(() -> !registry.findSubscriptions(s -> s.getSession().getUser().getName()
					.equals(owner.getId().toString())).isEmpty());
			notifications.notifyUser(owner.getId(), "REPORT_DECISION", "Reviewed", null);
			assertThat(frames.poll(5, TimeUnit.SECONDS)).contains("\"action\":\"CREATED\"", "Reviewed");
			var item = notifications.list(owner.getId()).getFirst();
			assertThat(item.read()).isFalse();
			assertThat(patch(token, item.id(), "{}").statusCode()).isEqualTo(400);
			assertThat(patch(token, item.id(), "{\"read\":true}").statusCode()).isEqualTo(200);
			assertThat(frames.poll(5, TimeUnit.SECONDS)).contains("\"action\":\"UPDATED\"", "\"read\":true");
			assertThat(notifications.list(owner.getId()).getFirst().read()).isTrue();
			assertThat(notifications.setRead(owner.getId(), item.id(), false).read()).isFalse();
		} finally {
			socket.abort();
		}
	}

	@Test
	void rejectsAnonymousAndForeignUpdates() throws Exception {
		String name = UUID.randomUUID().toString();
		var other = users.save(new AppUser(name, name + "@example.com", "unused"));
		try {
			notifications.notifyUser(owner.getId(), "SYSTEM", "Private", "/profile");
			long id = notifications.list(owner.getId()).getFirst().id();
			assertThat(notifications.list(other.getId())).isEmpty();
			assertThat(patch(null, id, "{\"read\":true}").statusCode()).isEqualTo(401);
			var response = patch(tokens.issue(other).value(), id, "{\"read\":true}");
			assertThat(response.statusCode()).isEqualTo(404);
			assertThat(response.body()).contains("\"status\":404").doesNotContain("Private");
			assertThat(notifications.list(owner.getId()).getFirst().read()).isFalse();
		} finally {
			users.delete(other);
		}
	}

	@Test
	@Transactional
	void shoppingRemindersAreDeliveredOnlyOnce() {
		long id = owner.getId();
		notifications.scheduleShoppingReminder(id, "list", "Shop", null, Instant.EPOCH);
		notifications.scheduleShoppingReminder(id, "later", "Later", null, Instant.now().plusSeconds(3600));
		notifications.deliverReminders();
		notifications.deliverReminders();
		assertThat(notifications.list(id)).extracting("type")
				.containsExactly("SHOPPING_REMINDER");
	}

	@ParameterizedTest
	@NullSource
	@ValueSource(ints = {6, 7, 8})
	@Transactional
	void expiryRemindersAreSentOnceExactlySevenDaysBeforeExpiry(Integer days) {
		long id = owner.getId();
		String name = jdbc.sql("SELECT name FROM ingredients ORDER BY id LIMIT 1").query(String.class).single();
		jdbc.sql("""
				INSERT INTO user_ingredients (user_id, ingredient_id, expires_on)
				SELECT ?, id, CURRENT_DATE + CAST(? AS integer) FROM ingredients ORDER BY id LIMIT 1
				""").param(id).param(days).update();
		notifications.deliverIngredientExpiryReminders();
		if (days == null || days != 7) {
			assertThat(notifications.list(id)).isEmpty();
			return;
		}
		notifications.deliverIngredientExpiryReminders();
		assertThat(notifications.list(id)).singleElement().satisfies(item -> {
			assertThat(item.type()).isEqualTo("INGREDIENT_EXPIRY");
			assertThat(item.message()).contains(name);
			assertThat(item.link()).isEqualTo("/my-ingredients");
			assertThat(item.read()).isFalse();
		});
	}

	@ParameterizedTest
	@ValueSource(booleans = {true, false})
	@Transactional
	void submissionReachesAdminsAndDecisionReachesAuthor(boolean approved) {
		long admin = jdbc.sql("""
				INSERT INTO app_users (username, email, password_hash, role)
				VALUES (?, ?, 'unused', 'ADMIN') RETURNING id
				""").params(UUID.randomUUID().toString(), UUID.randomUUID() + "@example.com").query(Long.class).single();
		long ingredient = jdbc.sql("SELECT id FROM ingredients LIMIT 1").query(Long.class).single();
		suggestions.submit(owner.getId(), ingredient, "New category", null);
		assertThat(notifications.list(owner.getId())).isEmpty();
		var notice = notifications.list(admin).getFirst();
		assertThat(notice.type()).isEqualTo("CATEGORY_SUGGESTION");
		var id = UUID.fromString(notice.link().split("=")[1]);
		String approvedName = "Reviewed category " + id;
		if (approved) {
			suggestions.approve(id, approvedName);
		} else {
			suggestions.reject(id);
		}
		assertThat(notifications.list(owner.getId())).singleElement().satisfies(decision -> {
			assertThat(decision.type()).isEqualTo("CATEGORY_DECISION");
			assertThat(decision.read()).isFalse();
			assertThat(decision.message()).contains("New category", approved ? "approved" : "rejected");
			if (approved) assertThat(decision.message()).contains(approvedName);
		});
		assertThat(notifications.list(admin)).hasSize(1);
	}

	private HttpResponse<String> patch(String token, long id, String body) throws Exception {
		var request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/notifications/" + id))
				.header("Content-Type", "application/json").method("PATCH", HttpRequest.BodyPublishers.ofString(body));
		if (token != null) request.header("Authorization", "Bearer " + token);
		return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
	}
}
