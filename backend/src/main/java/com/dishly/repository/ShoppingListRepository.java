package com.dishly.repository;

import java.util.List;
import java.util.Optional;

import com.dishly.dto.ShoppingList;
import com.dishly.dto.ShoppingList.Input;
import com.dishly.dto.ShoppingList.ItemInput;

public interface ShoppingListRepository {
    List<ShoppingList> active(long userId);
    List<ShoppingList> archived(long userId);
    Optional<ShoppingList> find(long userId, long id);
    boolean lock(long userId, long id, boolean archived);
    long create(long userId, Input input);
    void update(long id, Input input);
    void addItem(long id, ItemInput item);
    boolean updateItem(long id, long itemId, ItemInput item);
    boolean removeItem(long id, long itemId);
    boolean setPurchased(long id, long itemId, boolean purchased);
    void purchaseAll(long id);
    void archive(long id);
    void reactivate(long id);
    void copyItems(long sourceId, long targetId);
}
