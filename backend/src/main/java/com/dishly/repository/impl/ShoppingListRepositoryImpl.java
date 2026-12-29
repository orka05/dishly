package com.dishly.repository.impl;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import com.dishly.dto.ShoppingList;
import com.dishly.dto.ShoppingList.Input;
import com.dishly.dto.ShoppingList.Item;
import com.dishly.dto.ShoppingList.ItemInput;
import com.dishly.repository.ShoppingListRepository;

@Repository
public class ShoppingListRepositoryImpl implements ShoppingListRepository {
    private static final String SELECT = """
            SELECT l.id, l.name, l.created_at, l.planned_date, l.reminder_at, l.permanent, l.archived_at,
                   i.id AS item_id, i.ingredient_id, c.name AS ingredient_name, c.brand,
                   i.quantity, i.unit_code, i.purchased
            FROM shopping_lists l
            LEFT JOIN shopping_list_items i ON i.list_id = l.id
            LEFT JOIN ingredients c ON c.id = i.ingredient_id
            WHERE l.user_id = ?
            """;

    private final JdbcTemplate jdbc;

    public ShoppingListRepositoryImpl(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<ShoppingList> active(long userId) {
        return jdbc.query(SELECT + " AND l.archived_at IS NULL ORDER BY l.id DESC, i.id",
                this::readLists, userId);
    }

    @Override
    public List<ShoppingList> archived(long userId) {
        return jdbc.query(SELECT + " AND l.archived_at IS NOT NULL ORDER BY l.archived_at DESC, l.id DESC, i.id",
                this::readLists, userId);
    }

    @Override
    public Optional<ShoppingList> find(long userId, long id) {
        return jdbc.query(SELECT + " AND l.id = ? ORDER BY i.id", this::readLists, userId, id)
                .stream().findFirst();
    }

    private List<ShoppingList> readLists(ResultSet rows) throws SQLException {
        var lists = new ArrayList<ShoppingList>();
        while (rows.next()) {
            long id = rows.getLong("id");
            if (lists.isEmpty() || lists.getLast().id() != id) {
                lists.add(new ShoppingList(id, rows.getString("name"), rows.getTimestamp("created_at").toInstant(),
                        rows.getObject("planned_date", LocalDate.class), instant(rows, "reminder_at"),
                        rows.getBoolean("permanent"), instant(rows, "archived_at"), new ArrayList<>()));
            }
            if (rows.getObject("item_id") != null) {
                lists.getLast().items().add(new Item(rows.getLong("item_id"), rows.getLong("ingredient_id"),
                        rows.getString("ingredient_name"), rows.getString("brand"), rows.getBigDecimal("quantity"),
                        rows.getString("unit_code"), rows.getBoolean("purchased")));
            }
        }
        return lists;
    }

    private static Instant instant(ResultSet rows, String column) throws SQLException {
        Timestamp value = rows.getTimestamp(column);
        return value == null ? null : value.toInstant();
    }

    @Override
    public boolean lock(long userId, long id, boolean archived) {
        return !jdbc.queryForList("""
                SELECT id FROM shopping_lists
                WHERE user_id = ? AND id = ? AND (archived_at IS NOT NULL) = ? FOR UPDATE
                """, Long.class, userId, id, archived).isEmpty();
    }

    @Override
    public long create(long userId, Input input) {
        return jdbc.queryForObject("""
                INSERT INTO shopping_lists (user_id, name, planned_date, reminder_at, permanent)
                VALUES (?, ?, ?, ?, ?) RETURNING id
                """, Long.class, userId, input.name().strip(), input.plannedDate(),
                input.reminderAt() == null ? null : Timestamp.from(input.reminderAt()), input.permanent());
    }

    @Override
    public void update(long id, Input input) {
        jdbc.update("""
                UPDATE shopping_lists SET name = ?, planned_date = ?, reminder_at = ?, permanent = ?
                WHERE id = ?
                """, input.name().strip(), input.plannedDate(),
                input.reminderAt() == null ? null : Timestamp.from(input.reminderAt()), input.permanent(), id);
    }

    @Override
    public void addItem(long id, ItemInput item) {
        jdbc.update("""
                INSERT INTO shopping_list_items (list_id, ingredient_id, quantity, unit_code)
                VALUES (?, ?, ?, ?)
                ON CONFLICT (list_id, ingredient_id, unit_code) DO UPDATE
                SET quantity = shopping_list_items.quantity + excluded.quantity, purchased = false
                """, id, item.ingredientId(), item.quantity(), item.unitCode());
    }

    @Override
    public boolean updateItem(long id, long itemId, ItemInput item) {
        return jdbc.update("""
                UPDATE shopping_list_items SET quantity = ?, unit_code = ?
                WHERE list_id = ? AND id = ? AND ingredient_id = ?
                """, item.quantity(), item.unitCode(), id, itemId, item.ingredientId()) == 1;
    }

    @Override
    public boolean removeItem(long id, long itemId) {
        return jdbc.update("DELETE FROM shopping_list_items WHERE list_id = ? AND id = ?", id, itemId) == 1;
    }

    @Override
    public boolean setPurchased(long id, long itemId, boolean purchased) {
        return jdbc.update("UPDATE shopping_list_items SET purchased = ? WHERE list_id = ? AND id = ?",
                purchased, id, itemId) == 1;
    }

    @Override
    public void purchaseAll(long id) {
        jdbc.update("UPDATE shopping_list_items SET purchased = true WHERE list_id = ?", id);
    }

    @Override
    public void archive(long id) {
        jdbc.update("UPDATE shopping_lists SET archived_at = now() WHERE id = ?", id);
    }

    @Override
    public void reactivate(long id) {
        jdbc.update("UPDATE shopping_lists SET archived_at = NULL WHERE id = ?", id);
        // Keep partial progress, but start a completed shopping trip with unchecked items.
        jdbc.update("""
                UPDATE shopping_list_items SET purchased = false
                WHERE list_id = ? AND NOT EXISTS (
                    SELECT 1 FROM shopping_list_items WHERE list_id = ? AND NOT purchased
                )
                """, id, id);
    }

    @Override
    public void copyItems(long sourceId, long targetId) {
        jdbc.update("""
                INSERT INTO shopping_list_items (list_id, ingredient_id, quantity, unit_code)
                SELECT ?, ingredient_id, quantity, unit_code FROM shopping_list_items
                WHERE list_id = ? ORDER BY id
                """, targetId, sourceId);
    }
}
