package com.kcalgoal.verification;

import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EmailVerificationRepository extends JpaRepository<EmailVerification, UUID> {

    /** Newest code of any kind, used for the resend cooldown. */
    Optional<EmailVerification> findFirstByUser_IdOrderByCreatedAtDesc(UUID userId);

    /** Codes created since a moment, used for the hourly cap. */
    long countByUser_IdAndCreatedAtAfter(UUID userId, Instant since);

    /** Newest code that is neither used nor nullified. Row-locked so two checks cannot race on the attempt counter. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<EmailVerification> findFirstByUser_IdAndConsumedAtIsNullAndInvalidatedAtIsNullOrderByCreatedAtDesc(UUID userId);

    /** Nullifies every still-usable code of a user (called before issuing a fresh one). */
    @Modifying(flushAutomatically = true)
    @Query("update EmailVerification v set v.invalidatedAt = :now "
            + "where v.user.id = :userId and v.consumedAt is null and v.invalidatedAt is null")
    int invalidateAllUsable(@Param("userId") UUID userId, @Param("now") Instant now);
}