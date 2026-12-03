package com.kcalgoal.exercise;

import com.kcalgoal.goal.MuscleGroup;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ExerciseRepository extends JpaRepository<Exercise, UUID> {

    /** pattern must already be lower case and wrapped in % signs. Catalogue plus this user's own exercises. */
    @Query("select e from Exercise e where (e.ownerUserId is null or e.ownerUserId = :userId) "
            + "and lower(e.name) like :pattern order by e.name asc")
    List<Exercise> search(@Param("userId") UUID userId, @Param("pattern") String pattern);

    @Query("select e from Exercise e where (e.ownerUserId is null or e.ownerUserId = :userId) "
            + "and e.muscleGroup = :group and lower(e.name) like :pattern order by e.name asc")
    List<Exercise> searchGroup(@Param("userId") UUID userId, @Param("group") MuscleGroup group,
                               @Param("pattern") String pattern);

    @Query("select e from Exercise e where e.id = :id and (e.ownerUserId is null or e.ownerUserId = :userId)")
    Optional<Exercise> findVisible(@Param("id") UUID id, @Param("userId") UUID userId);

    @Query("select e from Exercise e where e.ownerUserId is null or e.ownerUserId = :userId")
    List<Exercise> allVisible(@Param("userId") UUID userId);

    long countByOwnerUserId(UUID ownerUserId);
}
