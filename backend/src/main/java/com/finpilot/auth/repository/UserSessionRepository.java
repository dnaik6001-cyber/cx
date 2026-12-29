package com.finpilot.auth.repository;

import com.finpilot.auth.entity.UserSession;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface UserSessionRepository extends JpaRepository<UserSession, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select session from UserSession session
            where session.refreshTokenHash = :tokenHash and session.expiresAt > :now
            """)
    Optional<UserSession> findActiveForRefresh(
            @Param("tokenHash") String tokenHash,
            @Param("now") Instant now
    );

    long deleteByRefreshTokenHash(String refreshTokenHash);

    @Modifying
    @Query("delete from UserSession session where session.user.id = :userId")
    long deleteAllForUser(@Param("userId") UUID userId);
}
