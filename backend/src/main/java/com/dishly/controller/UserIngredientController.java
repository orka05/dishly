package com.dishly.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.dishly.dto.UserIngredient;
import com.dishly.dto.UserIngredient.Input;
import com.dishly.repository.UserIngredientRepository;
import com.dishly.repository.UserIngredientRepository.MeasurementUnit;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/users/me/ingredients")
public class UserIngredientController {
    private final UserIngredientRepository repository;

    public UserIngredientController(UserIngredientRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    public List<UserIngredient> list(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "") String name) {
        return repository.findAll(userId(jwt), name.strip());
    }

    @GetMapping("/units")
    public List<MeasurementUnit> units() {
        return repository.findUnits();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserIngredient add(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody Input input) {
        validateCatalogReferences(input);
        return repository.insert(userId(jwt), input);
    }

    @PutMapping("/{ingredientId}")
    public UserIngredient update(@AuthenticationPrincipal Jwt jwt, @PathVariable long ingredientId,
            @Valid @RequestBody Input input) {
        validateCatalogReferences(input);
        return repository.update(userId(jwt), ingredientId, input).orElseThrow(this::notFound);
    }

    @DeleteMapping("/{ingredientId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal Jwt jwt, @PathVariable long ingredientId) {
        if (!repository.delete(userId(jwt), ingredientId)) {
            throw notFound();
        }
    }

    private void validateCatalogReferences(Input input) {
        if (!repository.containsIngredient(input.ingredientId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown ingredient.");
        }
        if (input.unitCode() != null && !repository.containsUnit(input.unitCode())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown measurement unit.");
        }
    }

    private static long userId(Jwt jwt) {
        return Long.parseLong(jwt.getSubject());
    }

    private ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Ingredient entry not found.");
    }
}
