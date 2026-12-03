package com.kcalgoal.diary;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DiaryEntryRepository extends JpaRepository<DiaryEntry, UUID> {

    @Query("select e from DiaryEntry e where e.userId = :userId and e.entryDate = :date order by e.createdAt asc")
    List<DiaryEntry> forDay(@Param("userId") UUID userId, @Param("date") LocalDate date);

    @Query("select e from DiaryEntry e where e.id = :id and e.userId = :userId")
    Optional<DiaryEntry> findOwned(@Param("id") UUID id, @Param("userId") UUID userId);

    /** Newest first; used for "recent foods". */
    @Query("select e from DiaryEntry e where e.userId = :userId order by e.createdAt desc")
    List<DiaryEntry> recent(@Param("userId") UUID userId, Pageable page);
}