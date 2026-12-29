package com.dishly.service;

import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;

import com.dishly.controller.GlobalExceptionHandler;
import com.dishly.controller.RecipeController;
import com.dishly.dto.MapArea;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@Transactional
class RecipeMapTests {
	private static final String MAP = "/dishly/recipe/map";

	@Autowired private JdbcClient jdbc;
	@Autowired private RecipeService service;
	private MockMvc mvc;

	@BeforeEach
	void setup() {
		mvc = MockMvcBuilders.standaloneSetup(new RecipeController(service))
				.setControllerAdvice(new GlobalExceptionHandler()).build();
	}

	@Test
	void groupsKnownPlacesAndIncludesAreasWithoutRecipes() throws Exception {
		place("Mapland", "North", 45);
		place("MAPLAND", "North", 47);
		place("Mapland", "South", 42);
		jdbc.sql("INSERT INTO locations(country) VALUES ('Unmapped place')").update();

		var areas = service.getMapAreas();
		assertThat(areas).filteredOn(a -> "Mapland".equalsIgnoreCase(a.country())).hasSize(3);
		assertThat(areas).filteredOn(a -> "Mapland".equalsIgnoreCase(a.country()) && a.region() == null)
				.singleElement().satisfies(area -> {
					assertThat(area.south()).isEqualTo(42);
					assertThat(area.north()).isEqualTo(47);
				});
		assertThat(areas).extracting(MapArea::country).doesNotContain("Unmapped place");
		mvc.perform(get(MAP + "/areas")).andExpect(status().isOk())
				.andExpect(jsonPath("$[?(@.region == 'North' && @.south == 45 && @.north == 47)]").isNotEmpty());
		mvc.perform(get(MAP).param("source", "AUTHOR").param("country", "Mapland"))
				.andExpect(status().isOk()).andExpect(jsonPath("$").isEmpty());
	}

	@Test
	void usesPublicationLocationAndReturnsOnlyPublicSummaryForSelectedArea() throws Exception {
		long home = place("Mapland", "North", 46);
		long origin = place("Testland", "East", 42);
		long current = place("Elsewhere", "South", 10);
		String username = "cook-" + UUID.randomUUID();
		long author = user(username, home);
		long recipe = jdbc.sql("""
				INSERT INTO recipes(author_id, title, meal_type_code, dish_type_code, diet_type_code,
				    servings, total_minutes, cover_image_path, origin_location_id)
				VALUES (?, 'Test soup', 'LUNCH', 'SOUP', 'VEGAN', 2, 15, '/cover.jpg', ?) RETURNING id
				""").params(author, origin).query(Long.class).single();
		jdbc.sql("UPDATE app_users SET location_id = ? WHERE id = ?").params(current, author).update();

		mvc.perform(get(MAP).param("source", "AUTHOR").param("country", " mapland ").param("region", "north"))
				.andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1))
				.andExpect(jsonPath("$[0].id").value(recipe)).andExpect(jsonPath("$[0].latitude").value(46))
				.andExpect(jsonPath("$[0].authorUsername").value(username))
				.andExpect(jsonPath("$[0].country").value("Mapland"))
				.andExpect(jsonPath("$[0].region").value("North"))
				.andExpect(jsonPath("$[0].origin").value("East, Testland"))
				.andExpect(jsonPath("$[0].coverImagePath").value("/cover.jpg"))
				.andExpect(jsonPath("$[0].dishType").isNotEmpty())
				.andExpect(jsonPath("$[0].averageRating").doesNotExist())
				.andExpect(jsonPath("$[0].email").doesNotExist());
		mvc.perform(get(MAP).param("source", "AUTHOR").param("country", "Elsewhere"))
				.andExpect(jsonPath("$").isEmpty());
		mvc.perform(get(MAP).param("source", "ORIGIN").param("country", "Mapland"))
				.andExpect(jsonPath("$").isEmpty());
		mvc.perform(get(MAP).param("source", "ORIGIN").param("country", "Testland").param("region", "South"))
				.andExpect(jsonPath("$").isEmpty());

		jdbc.sql("""
				INSERT INTO recipe_ratings(recipe_id, user_id, stars)
				VALUES (?, ?, 4), (?, ?, 5)
				""").params(recipe, author, recipe, user("reviewer-" + UUID.randomUUID(), home)).update();
		mvc.perform(get(MAP).param("source", "ORIGIN").param("country", "Testland"))
				.andExpect(status().isOk()).andExpect(jsonPath("$[0].latitude").value(42))
				.andExpect(jsonPath("$[0].country").value("Testland"))
				.andExpect(jsonPath("$[0].region").value("East"))
				.andExpect(jsonPath("$[0].averageRating").value(4.5));
	}

	@Test
	void rejectsInvalidSourceAndPlaceNames() throws Exception {
		mvc.perform(get(MAP)).andExpect(status().isBadRequest());
		mvc.perform(get(MAP).param("source", "PROFILE")).andExpect(status().isBadRequest());
		for (String name : new String[] {" ", "%", "123", "a".repeat(100)}) {
			mvc.perform(get(MAP).param("source", "AUTHOR").param("region", name))
					.andExpect(status().isBadRequest()).andExpect(jsonPath("$.status").value(400));
		}
	}

	private long user(String username, long location) {
		return jdbc.sql("""
				INSERT INTO app_users(username, email, password_hash, location_id, activated_at)
				VALUES (?, ?, 'test', ?, now()) RETURNING id
				""").params(username, username + "@example.test", location).query(Long.class).single();
	}

	private long place(String country, String region, int latitude) {
		return jdbc.sql("""
				INSERT INTO locations(country, region, latitude, longitude) VALUES (?, ?, ?, 20) RETURNING id
				""").params(country, region, latitude).query(Long.class).single();
	}
}
