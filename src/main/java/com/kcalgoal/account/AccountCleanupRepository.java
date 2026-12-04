package com.kcalgoal.account;

import com.kcalgoal.user.User;
import com.kcalgoal.user.UserStatus;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Queries used by the clean-up job (kept apart from UserRepository). */
public interface AccountCleanupRepository extends JpaRepository<User, UUID> {

    @Query("select u from User u where u.status = :status and u.deletionRequestedAt <= :cutoff")
    List<User> pendingDeletionBefore(@Param("status") UserStatus status, @Param("cutoff") Instant cutoff);

    @Query("select u from User u where u.status = :status and u.emailVerifiedAt is null and u.createdAt < :cutoff")
    List<User> unverifiedCreatedBefore(@Param("status") UserStatus status, @Param("cutoff") Instant cutoff);
}
