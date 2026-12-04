package com.kcalgoal.workout;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface WorkoutRepository extends JpaRepository<Workout, UUID> {

    @Query("select w from Workout w where w.id = :id and w.userId = :userId")
    Optional<Workout> findOwned(@Param("id") UUID id, @Param("userId") UUID userId);

    /** Newest first. Use [ACTIVE, PAUSED] for the unfinished one and [COMPLETED] for the history. */
    @Query("select w from Workout w where w.userId = :userId and w.status in :statuses "
            + "order by w.workoutDate desc, w.startedAt desc")
    List<Workout> byStatuses(@Param("userId") UUID userId, @Param("statuses") Collection<WorkoutStatus> statuses,
                             Pageable page);

    @Query("select count(w) from Workout w where w.userId = :userId and w.status = :status and w.workoutDate >= :from")
    long countSince(@Param("userId") UUID userId, @Param("status") WorkoutStatus status, @Param("from") LocalDate from);

    /** Workouts of one status on one day (used for the day's energy estimate). */
    @Query("select w from Workout w where w.userId = :userId and w.status = :status and w.workoutDate = :date")
    List<Workout> onDay(@Param("userId") UUID userId, @Param("status") WorkoutStatus status, @Param("date") LocalDate date);
}
