package com.kcalgoal.achievement;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AchievementRepository extends JpaRepository<Achievement, UUID> {

    @Query("select a from Achievement a where a.userId = :userId order by a.achievedOn desc, a.createdAt desc")
    List<Achievement> history(@Param("userId") UUID userId);

    @Query("select a from Achievement a where a.goalId = :goalId")
    List<Achievement> forGoal(@Param("goalId") UUID goalId);
}