package com.dishly.controller;

import com.dishly.dto.CatalogEntry;
import com.dishly.dto.CatalogIngredient;
import com.dishly.dto.CatalogItem;
import com.dishly.service.AdminCatalogService;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping(value = "/api/admin/catalogs", headers = "X-Requested-With=XMLHttpRequest")
public class AdminCatalogController {
	private final AdminCatalogService service;

	public AdminCatalogController(AdminCatalogService service) {
		this.service = service;
	}

	@GetMapping("/{catalog}")
	public ResponseEntity<List<CatalogItem>> list(@PathVariable String catalog) {
		return ResponseEntity.ok(service.list(catalog));
	}

	@GetMapping("/allergens/ingredients")
	public List<CatalogIngredient> ingredients(@RequestParam(required = false) String allergenCode) {
		return service.ingredients(allergenCode);
	}

	@PostMapping("/{catalog}")
	public ResponseEntity<CatalogEntry> create(@PathVariable String catalog, @RequestBody NameRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(service.create(catalog, request.name(), request.ingredientIds()));
	}

	@PutMapping("/{catalog}/{code}")
	public ResponseEntity<CatalogEntry> update(@PathVariable String catalog, @PathVariable String code,
			@RequestBody NameRequest request) {
		return ResponseEntity.ok(service.update(catalog, code, request.name(), request.ingredientIds(),
				request.targetCatalog()));
	}

	@DeleteMapping("/{catalog}/{code}")
	public ResponseEntity<Void> delete(@PathVariable String catalog, @PathVariable String code) {
		service.delete(catalog, code);
		return ResponseEntity.noContent().build();
	}

	@ExceptionHandler(DataIntegrityViolationException.class)
	ResponseEntity<Void> conflict() {
		return ResponseEntity.status(HttpStatus.CONFLICT).build();
	}

	public record NameRequest(String name, List<Long> ingredientIds, String targetCatalog) {}
}
