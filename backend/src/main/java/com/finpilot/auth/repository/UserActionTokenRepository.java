package com.finpilot.auth.repository;

import com.finpilot.auth.entity.UserActionToken;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface UserActionTokenRepository extends JpaRepository<UserActionToken, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select token from UserActionToken token
            where token.tokenHash = :tokenHash
              and token.purpose = :purpose
              and token.consumedAt is null
              and token.expiresAt > :now
            """)
    Optional<UserActionToken> findActiveForUpdate(
            @Param("tokenHash") String tokenHash,
            @Param("purpose") UserActionToken.Purpose purpose,
            @Param("now") Instant now
    );

    @Modifying
    @Query("""
            delete from UserActionToken token
            where token.user.id = :userId and token.purpose = :purpose
            """)
    void deleteAllForUserAndPurpose(
            @Param("userId") UUID userId,
            @Param("purpose") UserActionToken.Purpose purpose
    );
}
