package com.kcalgoal.workout;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface WorkoutSetRepository extends JpaRepository<WorkoutSet, UUID> {

    @Query("select s from WorkoutSet s where s.workoutId = :workoutId order by s.seq asc")
    List<WorkoutSet> forWorkout(@Param("workoutId") UUID workoutId);

    @Query("select s from WorkoutSet s where s.workoutId in :ids order by s.seq asc")
    List<WorkoutSet> forWorkouts(@Param("ids") Collection<UUID> ids);

    @Query("select s from WorkoutSet s where s.id = :id and s.workoutId = :workoutId and s.userId = :userId")
    Optional<WorkoutSet> findOwned(@Param("id") UUID id, @Param("workoutId") UUID workoutId,
                                   @Param("userId") UUID userId);

    /** Heaviest weight ever logged for this exercise (null when there is no history). */
    @Query("select max(s.weightKg) from WorkoutSet s where s.userId = :userId and s.exerciseId = :exerciseId")
    BigDecimal maxWeight(@Param("userId") UUID userId, @Param("exerciseId") UUID exerciseId);

    @Query("select max(s.seq) from WorkoutSet s where s.workoutId = :workoutId")
    Integer maxSeq(@Param("workoutId") UUID workoutId);

    /** Newest first; callers reverse when they need oldest first. */
    @Query("select s from WorkoutSet s where s.userId = :userId and s.exerciseId = :exerciseId "
            + "order by s.performedOn desc, s.createdAt desc")
    List<WorkoutSet> history(@Param("userId") UUID userId, @Param("exerciseId") UUID exerciseId, Pageable page);

    @Query("select s from WorkoutSet s where s.userId = :userId and s.performedOn >= :from")
    List<WorkoutSet> since(@Param("userId") UUID userId, @Param("from") LocalDate from);
}
