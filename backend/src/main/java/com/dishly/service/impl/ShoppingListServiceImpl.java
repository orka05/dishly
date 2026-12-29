package com.dishly.service.impl;

import java.time.Instant;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.dishly.dto.ShoppingList;
import com.dishly.dto.ShoppingList.Input;
import com.dishly.dto.ShoppingList.Item;
import com.dishly.dto.ShoppingList.ItemInput;
import com.dishly.repository.ShoppingListRepository;
import com.dishly.repository.UserIngredientRepository;
import com.dishly.service.NotificationService;
import com.dishly.service.ShoppingListService;

@Service
@Transactional
public class ShoppingListServiceImpl implements ShoppingListService {
    private final ShoppingListRepository lists;
    private final UserIngredientRepository catalog;
    private final NotificationService notifications;

    public ShoppingListServiceImpl(ShoppingListRepository lists, UserIngredientRepository catalog,
            NotificationService notifications) {
        this.lists = lists;
        this.catalog = catalog;
        this.notifications = notifications;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ShoppingList> active(long userId) {
        return lists.active(userId);
    }

    @Override
    public ShoppingList create(long userId, Input input) {
        validatePlan(input);
        return finishChange(userId, lists.create(userId, input), true);
    }

    @Override
    public ShoppingList update(long userId, long id, Input input) {
        validatePlan(input);
        lock(userId, id);
        lists.update(id, input);
        return finishChange(userId, id, true);
    }

    @Override
    public ShoppingList addItem(long userId, long id, ItemInput item) {
        lock(userId, id);
        validateItem(item);
        lists.addItem(id, item);
        return finishChange(userId, id, false);
    }

    @Override
    public ShoppingList updateItem(long userId, long id, long itemId, ItemInput item) {
        lock(userId, id);
        validateItem(item);
        requireItem(lists.updateItem(id, itemId, item));
        return finishChange(userId, id, false);
    }

    @Override
    public ShoppingList removeItem(long userId, long id, long itemId) {
        lock(userId, id);
        requireItem(lists.removeItem(id, itemId));
        return finishChange(userId, id, false);
    }

    @Override
    public ShoppingList setPurchased(long userId, long id, long itemId, boolean purchased) {
        lock(userId, id);
        requireItem(lists.setPurchased(id, itemId, purchased));
        return finishChange(userId, id, false);
    }

    @Override
    public ShoppingList purchaseAll(long userId, long id) {
        lock(userId, id);
        lists.purchaseAll(id);
        return finishChange(userId, id, false);
    }

    // Serialize changes to the same list so the last two checkmarks cannot miss completion.
    private void lock(long userId, long id) {
        if (!lists.lockActive(userId, id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Active shopping list not found.");
        }
    }

    private ShoppingList finishChange(long userId, long id, boolean planChanged) {
        ShoppingList list = lists.find(userId, id).orElseThrow();
        String key = Long.toString(id);
        if (!list.permanent() && !list.items().isEmpty() && list.items().stream().allMatch(Item::purchased)) {
            lists.archive(id);
            notifications.cancelShoppingReminder(userId, key);
            return lists.find(userId, id).orElseThrow();
        }
        if (planChanged) {
            if (list.reminderAt() != null && list.reminderAt().isAfter(Instant.now())) {
                notifications.scheduleShoppingReminder(userId, key, "Time to shop for " + list.name(),
                        "/groceries?list=" + id, list.reminderAt());
            } else {
                notifications.cancelShoppingReminder(userId, key);
            }
        }
        return list;
    }

    private void validatePlan(Input input) {
        if (input.reminderAt() != null && input.plannedDate() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A reminder needs a shopping date.");
        }
    }

    private void validateItem(ItemInput item) {
        if (!catalog.containsIngredient(item.ingredientId()) || !catalog.containsUnit(item.unitCode())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown ingredient or unit.");
        }
    }

    private void requireItem(boolean found) {
        if (!found) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Shopping list item not found.");
        }
    }
}
