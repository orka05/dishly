package com.dishly.service;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.dishly.dto.RecipeShoppingRequest;
import com.dishly.dto.RecipeShoppingRequest.Selection;
import com.dishly.dto.ShoppingList.Input;
import com.dishly.dto.ShoppingList.ItemInput;

@SpringBootTest
@Transactional
class ShoppingListTests {
    @Autowired private ShoppingListService lists;
    @Autowired private JdbcClient jdbc;
    private long owner;
    private long ingredient;

    @BeforeEach
    void setUp() {
        owner = createUser();
        ingredient = jdbc.sql("""
                INSERT INTO ingredients (name, category_code, default_unit_code)
                VALUES ('Test oats', 'GRAINS', 'G') RETURNING id
                """).query(Long.class).single();
    }

    @Test
    void keepsListsAndItemsPrivateAndMergesOnlyMatchingUnits() {
        long other = createUser();
        long id = lists.create(owner, new Input(" Weekly ", null, null, false)).id();
        long second = lists.create(owner, new Input("Trip", null, null, false)).id();
        assertEquals(2, lists.active(owner).size());
        assertTrue(lists.active(other).isEmpty());
        assertThrows(ResponseStatusException.class, () -> lists.addItem(other, id, item("G")));
        var first = lists.addItem(owner, id, item("G"));
        assertEquals("Weekly", first.name());
        long itemId = first.items().getFirst().id();
        assertThrows(ResponseStatusException.class, () -> lists.removeItem(owner, second, itemId));
        var merged = lists.addItem(owner, id, item("G"));
        assertEquals(0, new BigDecimal("2").compareTo(merged.items().getFirst().quantity()));
        var updated = lists.updateItem(owner, id, itemId, new ItemInput(ingredient, BigDecimal.TEN, "KG"));
        assertEquals("KG", updated.items().getFirst().unitCode());
        assertEquals(0, BigDecimal.TEN.compareTo(updated.items().getFirst().quantity()));
        assertEquals(2, lists.addItem(owner, id, item("G")).items().size());
        assertEquals(1, lists.removeItem(owner, id, itemId).items().size());
    }

    @Test
    void permanentAndEmptyListsStayActiveAndCheckmarksCanBeUndone() {
        long id = lists.create(owner, new Input("Basics", null, null, true)).id();
        long itemId = lists.addItem(owner, id, item("G")).items().getFirst().id();
        assertNull(lists.purchaseAll(owner, id).archivedAt());
        assertTrue(lists.active(owner).getFirst().items().getFirst().purchased());
        assertFalse(lists.setPurchased(owner, id, itemId, false).items().getFirst().purchased());
        lists.removeItem(owner, id, itemId);
        lists.update(owner, id, new Input("Weekend", null, null, false));
        assertNull(lists.purchaseAll(owner, id).archivedAt());
        lists.addItem(owner, id, item("G"));
        assertNotNull(lists.purchaseAll(owner, id).archivedAt());
        assertTrue(lists.active(owner).isEmpty());
    }

    @Test
    void reschedulesAndCancelsRemindersAndArchivesOnLastPurchase() {
        Instant due = Instant.now().plus(1, ChronoUnit.DAYS).truncatedTo(ChronoUnit.MINUTES);
        LocalDate date = LocalDate.now().plusDays(1);
        long id = lists.create(owner, new Input("Weekend", date, due, false)).id();
        assertEquals(due, reminder(id));
        lists.update(owner, id, new Input("Tomorrow", date, null, false));
        assertNull(reminder(id));
        lists.update(owner, id, new Input("Tomorrow", date, due.plusSeconds(60), false));
        assertEquals(due.plusSeconds(60), reminder(id));
        lists.addItem(owner, id, item("G"));
        var items = lists.addItem(owner, id, item("KG")).items();
        assertNull(lists.setPurchased(owner, id, items.getFirst().id(), true).archivedAt());
        assertNotNull(lists.setPurchased(owner, id, items.getLast().id(), true).archivedAt());
        assertNull(reminder(id));
        assertTrue(lists.active(owner).isEmpty());
        assertThrows(ResponseStatusException.class, () -> lists.addItem(owner, id, item("G")));
    }

    @Test
    void scalesRecipeAmountsAndCombinesWithAnExistingListWithoutChangingRecipe() {
        long recipe = createRecipe();
        var measured = new Selection(1, ingredient, null, null);
        var unmeasured = new Selection(2, ingredient, BigDecimal.ONE, "KG");
        var created = lists.addFromRecipe(owner, recipe,
                new RecipeShoppingRequest(null, "Dinner", 2, List.of(measured, unmeasured)));
        assertEquals(2, created.items().size());
        assertEquals(new BigDecimal("66.667"), created.items().getFirst().quantity());
        assertEquals("G", created.items().getFirst().unitCode());
        assertEquals("KG", created.items().getLast().unitCode());
        assertEquals(new BigDecimal("1.000"), created.items().getLast().quantity());

        var updated = lists.addFromRecipe(owner, recipe,
                new RecipeShoppingRequest(created.id(), null, 6, List.of(measured)));
        assertEquals(1, lists.active(owner).size());
        assertEquals(new BigDecimal("266.667"), updated.items().getFirst().quantity());
        assertEquals(new BigDecimal("100.000"), jdbc.sql(
                "SELECT quantity FROM recipe_ingredients WHERE recipe_id = ? AND position = 1")
                .param(recipe).query(BigDecimal.class).single());
    }

    @Test
    void rejectsForeignArchivedOrInvalidRecipeImportsWithoutPartialChanges() {
        long recipe = createRecipe();
        long id = lists.create(owner, new Input("Lunch", null, null, false)).id();
        var selected = new Selection(1, ingredient, null, null);
        var request = new RecipeShoppingRequest(id, null, 3, List.of(selected));
        long other = createUser();
        assertThrows(ResponseStatusException.class, () -> lists.addFromRecipe(other, recipe, request));
        assertThrows(ResponseStatusException.class, () -> lists.addFromRecipe(owner, recipe,
                new RecipeShoppingRequest(id, null, 3, List.of(selected, selected))));
        assertTrue(lists.active(owner).getFirst().items().isEmpty());
        assertThrows(ResponseStatusException.class, () -> lists.addFromRecipe(owner, recipe,
                new RecipeShoppingRequest(null, "Invalid", 3, List.of(selected, new Selection(2, ingredient, null, null)))));
        assertEquals(1, lists.active(owner).size());
        lists.addFromRecipe(owner, recipe, request);
        lists.purchaseAll(owner, id);
        assertThrows(ResponseStatusException.class, () -> lists.addFromRecipe(owner, recipe, request));
    }

    @ParameterizedTest
    @CsvSource({
            "100, 1, 33.333",
            "100, 3, 100.000",
            "100, 99, 3300.000",
            "0.001, 1, 0.001",
            "0.005, 2, 0.003"
    })
    void scalesOnlySelectedIngredientsUsingTheStoredAmountAndUnit(
            BigDecimal amount, int servings, BigDecimal expected) {
        long recipe = createRecipe();
        jdbc.sql("UPDATE recipe_ingredients SET quantity = ? WHERE recipe_id = ? AND position = 1")
                .params(amount, recipe).update();
        var selected = new Selection(1, ingredient, BigDecimal.TEN, "KG");
        var list = lists.addFromRecipe(owner, recipe,
                new RecipeShoppingRequest(null, "Breakfast", servings, List.of(selected)));

        assertEquals(1, list.items().size());
        assertEquals("G", list.items().getFirst().unitCode());
        assertEquals(expected, list.items().getFirst().quantity());
    }

    @Test
    void mergesRepeatedIngredientsAndReopensOnlyMatchingPurchasedItems() {
        long recipe = createRecipe();
        var due = Instant.now().plus(1, ChronoUnit.DAYS).truncatedTo(ChronoUnit.MINUTES);
        long id = lists.create(owner, new Input("Pantry", LocalDate.now().plusDays(1), due, true)).id();
        lists.addItem(owner, id, item("G"));
        lists.addItem(owner, id, item("KG"));
        lists.purchaseAll(owner, id);

        var result = lists.addFromRecipe(owner, recipe, new RecipeShoppingRequest(id, null, 6, List.of(
                new Selection(1, ingredient, null, null),
                new Selection(2, ingredient, new BigDecimal("2.5"), "G"))));

        assertTrue(result.permanent());
        assertEquals(due, reminder(id));
        assertEquals(2, result.items().size());
        assertEquals(new BigDecimal("203.500"), result.items().getFirst().quantity());
        assertFalse(result.items().getFirst().purchased());
        assertEquals(new BigDecimal("1.000"), result.items().getLast().quantity());
        assertTrue(result.items().getLast().purchased());
    }

    @Test
    void rejectsAmbiguousDestinationMismatchedIngredientAndUnknownUnit() {
        long recipe = createRecipe();
        var list = lists.create(owner, new Input("Original", null, null, false));
        var selection = List.of(new Selection(1, ingredient, null, null));
        var invalid = List.of(
                new RecipeShoppingRequest(null, null, 3, selection),
                new RecipeShoppingRequest(null, "  ", 3, selection),
                new RecipeShoppingRequest(list.id(), "Another", 3, selection),
                new RecipeShoppingRequest(list.id(), null, 3, List.of(new Selection(1, ingredient + 1, null, null))),
                new RecipeShoppingRequest(list.id(), null, 3, List.of(new Selection(3, ingredient, null, null))),
                new RecipeShoppingRequest(null, "New", 3, List.of(new Selection(2, ingredient, BigDecimal.ONE, "UNKNOWN"))));
        for (var request : invalid) {
            var error = assertThrows(ResponseStatusException.class,
                    () -> lists.addFromRecipe(owner, recipe, request));
            assertEquals(400, error.getStatusCode().value());
        }
        assertEquals(List.of(list), lists.active(owner));
    }

    @Test
    void archivesAndResumesUnfinishedPermanentListWithItsReminder() {
        var due = Instant.now().plus(1, ChronoUnit.DAYS).truncatedTo(ChronoUnit.MINUTES);
        long id = lists.create(owner, new Input("Pantry", LocalDate.now().plusDays(1), due, true)).id();
        long first = lists.addItem(owner, id, item("G")).items().getFirst().id();
        lists.addItem(owner, id, item("KG"));
        var original = lists.setPurchased(owner, id, first, true);

        var archived = lists.archive(owner, id);
        assertNotNull(archived.archivedAt());
        assertEquals(original.items(), archived.items());
        assertEquals(List.of(archived), lists.archived(owner));
        assertTrue(lists.active(owner).isEmpty());
        assertNull(reminder(id));
        assertThrows(ResponseStatusException.class, () -> lists.removeItem(owner, id, first));

        assertEquals(original, lists.reactivate(owner, id));
        assertEquals(due, reminder(id));
        assertTrue(lists.archived(owner).isEmpty());
        assertEquals(List.of(original), lists.active(owner));
    }

    @Test
    void copyingCompletedListCreatesIndependentUncheckedItemsAndKeepsOriginalArchived() {
        long id = lists.create(owner, new Input("Trip", null, null, false)).id();
        lists.addItem(owner, id, item("G"));
        lists.addItem(owner, id, item("KG"));
        var archived = lists.purchaseAll(owner, id);
        var due = Instant.now().plus(1, ChronoUnit.DAYS).truncatedTo(ChronoUnit.MINUTES);
        var copy = lists.copy(owner, id, new Input("Next trip", LocalDate.now().plusDays(1), due, true));
        assertNotEquals(id, copy.id());
        assertEquals("Next trip", copy.name());
        assertTrue(copy.permanent());
        assertEquals(due, reminder(copy.id()));
        assertEquals(List.of(copy), lists.active(owner));
        assertEquals(2, copy.items().size());
        for (int index = 0; index < 2; index++) {
            var source = archived.items().get(index);
            var target = copy.items().get(index);
            assertNotEquals(source.id(), target.id());
            assertEquals(source.ingredientId(), target.ingredientId());
            assertEquals(source.unitCode(), target.unitCode());
            assertEquals(source.quantity(), target.quantity());
            assertFalse(target.purchased());
        }
        lists.removeItem(owner, copy.id(), copy.items().getFirst().id());
        assertEquals(List.of(archived), lists.archived(owner));
    }

    @Test
    void reactivatingCompletedListResetsChecksAndDoesNotReissueExpiredReminder() {
        long id = lists.create(owner, new Input("Trip", LocalDate.now().minusDays(1), Instant.EPOCH, false)).id();
        lists.addItem(owner, id, item("G"));
        lists.purchaseAll(owner, id);
        var resumed = lists.reactivate(owner, id);
        assertEquals(id, resumed.id());
        assertNull(resumed.archivedAt());
        assertFalse(resumed.items().getFirst().purchased());
        assertNull(reminder(id));
        assertNotNull(lists.purchaseAll(owner, id).archivedAt());
    }

    @Test
    void enforcesOwnershipAndArchiveStateEvenForEmptyLists() {
        long other = createUser();
        var input = new Input("Empty", null, null, false);
        long id = lists.create(owner, input).id();
        assertThrows(ResponseStatusException.class, () -> lists.archive(other, id));
        assertThrows(ResponseStatusException.class, () -> lists.copy(owner, id, input));
        assertThrows(ResponseStatusException.class, () -> lists.reactivate(owner, id));
        var archived = lists.archive(owner, id);
        assertTrue(lists.archived(other).isEmpty());
        assertThrows(ResponseStatusException.class, () -> lists.archive(owner, id));
        assertThrows(ResponseStatusException.class, () -> lists.copy(other, id, input));
        assertThrows(ResponseStatusException.class, () -> lists.reactivate(other, id));
        assertEquals(List.of(archived), lists.archived(owner));
        assertTrue(lists.copy(owner, id, input).items().isEmpty());
        assertNull(lists.reactivate(owner, id).archivedAt());
    }

    private long createRecipe() {
        long id = jdbc.sql("""
                INSERT INTO recipes (author_id, title, meal_type_code, dish_type_code, diet_type_code,
                                     servings, total_minutes, cover_image_path)
                VALUES (?, 'Oats', (SELECT min(code) FROM meal_types), (SELECT min(code) FROM dish_types),
                        (SELECT min(code) FROM diet_types), 3, 5, 'test.jpg') RETURNING id
                """).param(owner).query(Long.class).single();
        jdbc.sql("""
                INSERT INTO recipe_ingredients (recipe_id, position, ingredient_id, quantity, unit_code)
                VALUES (?, 1, ?, 100, 'G'), (?, 2, ?, NULL, NULL)
                """).params(id, ingredient, id, ingredient).update();
        return id;
    }

    private Instant reminder(long id) {
        return jdbc.sql("SELECT due_at FROM shopping_reminders WHERE recipient_id = ? AND list_key = ?")
                .params(owner, Long.toString(id)).query((row, index) -> row.getTimestamp(1).toInstant())
                .optional().orElse(null);
    }

    private ItemInput item(String unit) {
        return new ItemInput(ingredient, BigDecimal.ONE, unit);
    }

    private long createUser() {
        String name = "shopping-" + UUID.randomUUID();
        return jdbc.sql("""
                INSERT INTO app_users (username, email, password_hash, activated_at)
                VALUES (?, ?, 'test-hash', now()) RETURNING id
                """).params(name, name + "@example.test").query(Long.class).single();
    }
}
