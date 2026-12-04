package com.kcalgoal.social;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AuthIdentityRepository extends JpaRepository<AuthIdentity, UUID> {

    @Query("select i from AuthIdentity i where i.provider = :provider and i.subject = :subject")
    Optional<AuthIdentity> findIdentity(@Param("provider") Provider provider, @Param("subject") String subject);

    boolean existsByUserId(UUID userId);
}
