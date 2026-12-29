package com.dishly.service;

import java.util.List;

import com.dishly.dto.RecipeShoppingRequest;
import com.dishly.dto.ShoppingList;
import com.dishly.dto.ShoppingList.Input;
import com.dishly.dto.ShoppingList.ItemInput;

public interface ShoppingListService {
    List<ShoppingList> active(long userId);
    List<ShoppingList> archived(long userId);
    ShoppingList archive(long userId, long id);
    ShoppingList reactivate(long userId, long id);
    ShoppingList copy(long userId, long id, Input input);
    ShoppingList create(long userId, Input input);
    ShoppingList addFromRecipe(long userId, long recipeId, RecipeShoppingRequest request);
    ShoppingList update(long userId, long id, Input input);
    ShoppingList addItem(long userId, long id, ItemInput item);
    ShoppingList updateItem(long userId, long id, long itemId, ItemInput item);
    ShoppingList removeItem(long userId, long id, long itemId);
    ShoppingList setPurchased(long userId, long id, long itemId, boolean purchased);
    ShoppingList purchaseAll(long userId, long id);
}
