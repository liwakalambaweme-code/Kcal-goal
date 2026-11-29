package com.kcalgoal.session;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserSessionRepository extends JpaRepository<UserSession, UUID> {

    Optional<UserSession> findByTokenHash(String tokenHash);

    @Modifying(flushAutomatically = true)
    @Query("update UserSession s set s.revokedAt = :now where s.user.id = :userId and s.revokedAt is null")
    int revokeAllForUser(@Param("userId") UUID userId, @Param("now") Instant now);
        @Modifying(flushAutomatically = true)
    @Query("update UserSession s set s.revokedAt = :now "
            + "where s.user.id = :userId and s.id <> :keepId and s.revokedAt is null")
    int revokeOthers(@Param("userId") UUID userId, @Param("keepId") UUID keepId, @Param("now") Instant now);
}