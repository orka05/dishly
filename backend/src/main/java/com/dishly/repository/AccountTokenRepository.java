package com.dishly.repository;

import java.time.Instant;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.dishly.model.AccountToken;
import com.dishly.model.AppUser;
import com.dishly.model.TokenPurpose;

public interface AccountTokenRepository extends JpaRepository<AccountToken, byte[]> {

	/** Marks the user's unused tokens with the given purpose as used, so their links stop working. */
	@Modifying
	@Query("""
			update AccountToken token set token.usedAt = :now
			where token.user = :user and token.purpose = :purpose and token.usedAt is null
			""")
	int markUnusedAsUsed(@Param("user") AppUser user, @Param("purpose") TokenPurpose purpose,
			@Param("now") Instant now);
}
