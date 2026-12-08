package com.dishly.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.transaction.annotation.Transactional;

import com.dishly.dto.UserIngredient.Input;
import com.dishly.repository.UserIngredientRepository;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
@Sql("file:database/add-user-ingredient-details.sql")
class UserIngredientRepositoryTests {
    @Autowired
    private UserIngredientRepository repository;

    @Autowired
    private JdbcClient jdbc;

    @Test
    void savesOptionalDetailsAndKeepsEntriesPrivate() {
        long owner = createUser();
        long otherUser = createUser();
        long ingredient = jdbc.sql("""
                INSERT INTO ingredients (name, category_code, default_unit_code)
                VALUES ('Test oats', 'GRAINS', 'G') RETURNING id
                """).query(Long.class).single();
        var expiresOn = LocalDate.of(2027, 1, 15);
        var added = repository.insert(owner, new Input(ingredient, "Sample brand",
                new BigDecimal("250"), "G", expiresOn));

        assertEquals("Sample brand", added.brand());
        assertEquals(0, new BigDecimal("250").compareTo(added.quantity()));
        assertEquals("G", added.unitCode());
        assertEquals(expiresOn, added.expiresOn());
        assertEquals(List.of(added), repository.findAll(owner, ""));
        assertEquals(List.of(added), repository.findAll(owner, "OATS"));
        assertTrue(repository.findAll(owner, "%").isEmpty());

        var edit = new Input(ingredient, null, null, null, null);
        assertTrue(repository.findAll(otherUser, "").isEmpty());
        assertTrue(repository.update(otherUser, ingredient, edit).isEmpty());
        assertFalse(repository.delete(otherUser, ingredient));
        assertNull(repository.update(owner, ingredient, edit).orElseThrow().quantity());
        assertTrue(repository.delete(owner, ingredient));
        assertTrue(repository.findAll(owner, "").isEmpty());
    }

    private long createUser() {
        String username = "ingredient-test-" + UUID.randomUUID();
        return jdbc.sql("""
                INSERT INTO app_users (username, email, password_hash, activated_at)
                VALUES (:username, :email, 'test-hash', now()) RETURNING id
                """).param("username", username).param("email", username + "@example.test")
                .query(Long.class).single();
    }
}
