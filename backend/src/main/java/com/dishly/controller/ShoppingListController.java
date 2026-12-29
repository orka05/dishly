package com.dishly.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.dishly.dto.RecipeShoppingRequest;
import com.dishly.dto.ShoppingList;
import com.dishly.dto.ShoppingList.Input;
import com.dishly.dto.ShoppingList.ItemInput;
import com.dishly.dto.ShoppingList.Purchase;
import com.dishly.service.ShoppingListService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/users/me/shopping-lists")
public class ShoppingListController {
    private final ShoppingListService lists;

    public ShoppingListController(ShoppingListService lists) {
        this.lists = lists;
    }

    @GetMapping
    public List<ShoppingList> active(@AuthenticationPrincipal Jwt jwt) {
        return lists.active(userId(jwt));
    }

    @GetMapping("/archive")
    public List<ShoppingList> archived(@AuthenticationPrincipal Jwt jwt) {
        return lists.archived(userId(jwt));
    }

    @PatchMapping("/{id}/archive")
    public ShoppingList archive(@AuthenticationPrincipal Jwt jwt, @PathVariable long id) {
        return lists.archive(userId(jwt), id);
    }

    @PatchMapping("/{id}/reactivate")
    public ShoppingList reactivate(@AuthenticationPrincipal Jwt jwt, @PathVariable long id) {
        return lists.reactivate(userId(jwt), id);
    }

    @PostMapping("/{id}/copy")
    @ResponseStatus(HttpStatus.CREATED)
    public ShoppingList copy(@AuthenticationPrincipal Jwt jwt, @PathVariable long id,
            @Valid @RequestBody Input input) {
        return lists.copy(userId(jwt), id, input);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ShoppingList create(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody Input input) {
        return lists.create(userId(jwt), input);
    }

    @PostMapping("/from-recipe/{recipeId}")
    public ShoppingList addFromRecipe(@AuthenticationPrincipal Jwt jwt, @PathVariable long recipeId,
            @Valid @RequestBody RecipeShoppingRequest request) {
        return lists.addFromRecipe(userId(jwt), recipeId, request);
    }

    @PutMapping("/{id}")
    public ShoppingList update(@AuthenticationPrincipal Jwt jwt, @PathVariable long id,
            @Valid @RequestBody Input input) {
        return lists.update(userId(jwt), id, input);
    }

    @PostMapping("/{id}/items")
    public ShoppingList addItem(@AuthenticationPrincipal Jwt jwt, @PathVariable long id,
            @Valid @RequestBody ItemInput input) {
        return lists.addItem(userId(jwt), id, input);
    }

    @PutMapping("/{id}/items/{itemId}")
    public ShoppingList updateItem(@AuthenticationPrincipal Jwt jwt, @PathVariable long id,
            @PathVariable long itemId, @Valid @RequestBody ItemInput input) {
        return lists.updateItem(userId(jwt), id, itemId, input);
    }

    @DeleteMapping("/{id}/items/{itemId}")
    public ShoppingList removeItem(@AuthenticationPrincipal Jwt jwt, @PathVariable long id,
            @PathVariable long itemId) {
        return lists.removeItem(userId(jwt), id, itemId);
    }

    @PatchMapping("/{id}/items/{itemId}")
    public ShoppingList setPurchased(@AuthenticationPrincipal Jwt jwt, @PathVariable long id,
            @PathVariable long itemId, @Valid @RequestBody Purchase input) {
        return lists.setPurchased(userId(jwt), id, itemId, input.purchased());
    }

    @PatchMapping("/{id}/purchase-all")
    public ShoppingList purchaseAll(@AuthenticationPrincipal Jwt jwt, @PathVariable long id) {
        return lists.purchaseAll(userId(jwt), id);
    }

    private static long userId(Jwt jwt) {
        return Long.parseLong(jwt.getSubject());
    }
}
