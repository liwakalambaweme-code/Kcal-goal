package com.kcalgoal.goal;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface GoalRepository extends JpaRepository<Goal, UUID> {

    @Query("select g from Goal g where g.userId = :userId and g.status = com.kcalgoal.goal.GoalStatus.ACTIVE")
    Optional<Goal> findActive(@Param("userId") UUID userId);

    @Query("select g from Goal g where g.userId = :userId order by g.startedAt desc")
    List<Goal> history(@Param("userId") UUID userId);
}