package com.kcalgoal.sleep;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SleepRepository extends JpaRepository<SleepEntry, UUID> {

    @Query("select s from SleepEntry s where s.userId = :userId and s.wakeTime is null")
    Optional<SleepEntry> findOpen(@Param("userId") UUID userId);

    @Query("select s from SleepEntry s where s.id = :id and s.userId = :userId")
    Optional<SleepEntry> findOwned(@Param("id") UUID id, @Param("userId") UUID userId);

    @Query("select s from SleepEntry s where s.userId = :userId and s.sleepDate >= :from order by s.wakeTime desc")
    List<SleepEntry> since(@Param("userId") UUID userId, @Param("from") LocalDate from);
}
