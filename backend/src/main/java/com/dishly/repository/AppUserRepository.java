package com.dishly.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.dishly.model.AppUser;
import jakarta.persistence.LockModeType;

public interface AppUserRepository extends JpaRepository<AppUser, Long> {

	/** Checks whether a username exists, ignoring case. */
	boolean existsByUsernameIgnoreCase(String username);

	/** Checks whether an email address exists, ignoring case. */
	boolean existsByEmailIgnoreCase(String email);

	/** Finds a user by username, ignoring case. */
	Optional<AppUser> findByUsernameIgnoreCase(String username);

	/** Finds a user by email address, ignoring case. */
	Optional<AppUser> findByEmailIgnoreCase(String email);

	/** Finds a user by ID and locks the row for the current transaction. */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select user from AppUser user where user.id = :id")
	Optional<AppUser> findByIdForUpdate(@Param("id") long id);
}
