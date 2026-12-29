package com.dishly.service.impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.dishly.dto.RecipeDetails.Ingredient;
import com.dishly.dto.RecipeShoppingRequest;
import com.dishly.dto.ShoppingList;
import com.dishly.dto.ShoppingList.Input;
import com.dishly.dto.ShoppingList.Item;
import com.dishly.dto.ShoppingList.ItemInput;
import com.dishly.repository.RecipeRepository;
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
    private final RecipeRepository recipes;

    public ShoppingListServiceImpl(ShoppingListRepository lists, UserIngredientRepository catalog,
            NotificationService notifications, RecipeRepository recipes) {
        this.lists = lists;
        this.catalog = catalog;
        this.notifications = notifications;
        this.recipes = recipes;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ShoppingList> active(long userId) {
        return lists.active(userId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ShoppingList> archived(long userId) {
        return lists.archived(userId);
    }

    @Override
    public ShoppingList archive(long userId, long id) {
        lock(userId, id);
        return archiveLocked(userId, id);
    }

    private ShoppingList archiveLocked(long userId, long id) {
        lists.archive(id);
        notifications.cancelShoppingReminder(userId, Long.toString(id));
        return lists.find(userId, id).orElseThrow();
    }

    @Override
    public ShoppingList reactivate(long userId, long id) {
        lockArchived(userId, id);
        lists.reactivate(id);
        return finishChange(userId, id, true);
    }

    @Override
    public ShoppingList copy(long userId, long id, Input input) {
        validatePlan(input);
        lockArchived(userId, id);
        long copyId = lists.create(userId, input);
        lists.copyItems(id, copyId);
        return finishChange(userId, copyId, true);
    }

    @Override
    public ShoppingList create(long userId, Input input) {
        validatePlan(input);
        return finishChange(userId, lists.create(userId, input), true);
    }

    @Override
    public ShoppingList addFromRecipe(long userId, long recipeId, RecipeShoppingRequest request) {
        boolean creating = request.listId() == null;
        if (creating != (request.newListName() != null) || (creating && request.newListName().isBlank())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose an active list or name a new list.");
        }
        var recipe = recipes.findSummaryById(recipeId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Recipe not found."));
        var byPosition = new HashMap<Integer, Ingredient>();
        for (var ingredient : recipes.findIngredientsByRecipeId(recipeId)) {
            byPosition.put(ingredient.position(), ingredient);
        }

        var items = new ArrayList<ItemInput>();
        for (var selection : request.ingredients()) {
            var ingredient = byPosition.remove(selection.position());
            if (ingredient == null || ingredient.id() != selection.ingredientId()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid or repeated recipe ingredient.");
            }
            BigDecimal quantity;
            String unit;
            if (ingredient.quantity() == null) {
                quantity = selection.quantity();
                unit = selection.unitCode();
                if (quantity == null || unit == null || !catalog.containsUnit(unit)) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter a shopping quantity and unit.");
                }
            } else {
                quantity = ingredient.quantity().multiply(BigDecimal.valueOf(request.servings()))
                        .divide(BigDecimal.valueOf(recipe.card().servings()), 3, RoundingMode.HALF_UP)
                        .max(new BigDecimal("0.001"));
                unit = ingredient.unitCode();
            }
            items.add(new ItemInput(ingredient.id(), quantity, unit));
        }
        long id;
        if (creating) {
            id = lists.create(userId, new Input(request.newListName(), null, null, false));
        } else {
            id = request.listId();
            lock(userId, id);
        }
        for (var item : items) {
            lists.addItem(id, item);
        }
        return lists.find(userId, id).orElseThrow();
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
        if (!lists.lock(userId, id, false)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Active shopping list not found.");
        }
    }

    private void lockArchived(long userId, long id) {
        if (!lists.lock(userId, id, true)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Archived shopping list not found.");
        }
    }

    private ShoppingList finishChange(long userId, long id, boolean planChanged) {
        ShoppingList list = lists.find(userId, id).orElseThrow();
        String key = Long.toString(id);
        if (!list.permanent() && !list.items().isEmpty() && list.items().stream().allMatch(Item::purchased)) {
            return archiveLocked(userId, id);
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
