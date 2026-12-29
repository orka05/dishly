package com.dishly.service;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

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
