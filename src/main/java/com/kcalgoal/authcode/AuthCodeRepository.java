package com.kcalgoal.authcode;

import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AuthCodeRepository extends JpaRepository<AuthCode, UUID> {

    Optional<AuthCode> findFirstByUser_IdAndPurposeOrderByCreatedAtDesc(UUID userId, AuthCodePurpose purpose);

    long countByUser_IdAndPurposeAndCreatedAtAfter(UUID userId, AuthCodePurpose purpose, Instant since);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<AuthCode> findFirstByUser_IdAndPurposeAndConsumedAtIsNullAndInvalidatedAtIsNullOrderByCreatedAtDesc(
            UUID userId, AuthCodePurpose purpose);

    @Modifying(flushAutomatically = true)
    @Query("update AuthCode c set c.invalidatedAt = :now "
            + "where c.user.id = :userId and c.purpose = :purpose "
            + "and c.consumedAt is null and c.invalidatedAt is null")
    int invalidateAllUsable(@Param("userId") UUID userId,
                            @Param("purpose") AuthCodePurpose purpose,
                            @Param("now") Instant now);
}