package com.kcalgoal.device;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface StepEntryRepository extends JpaRepository<StepEntry, UUID> {

    @Query("select s from StepEntry s where s.deviceId = :deviceId and s.entryDate = :date")
    Optional<StepEntry> findForDay(@Param("deviceId") UUID deviceId, @Param("date") LocalDate date);

    @Query("select s from StepEntry s where s.deviceId = :deviceId and s.entryDate >= :from and s.entryDate <= :to "
            + "order by s.entryDate asc")
    List<StepEntry> range(@Param("deviceId") UUID deviceId, @Param("from") LocalDate from, @Param("to") LocalDate to);
}
