package com.kcalgoal.diary;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface WaterEntryRepository extends JpaRepository<WaterEntry, UUID> {

    @Query("select w from WaterEntry w where w.userId = :userId and w.entryDate = :date order by w.createdAt asc")
    List<WaterEntry> forDay(@Param("userId") UUID userId, @Param("date") LocalDate date);

    @Query("select w from WaterEntry w where w.id = :id and w.userId = :userId")
    Optional<WaterEntry> findOwned(@Param("id") UUID id, @Param("userId") UUID userId);
}