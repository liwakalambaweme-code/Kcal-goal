package com.kcalgoal.weight;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface WeightEntryRepository extends JpaRepository<WeightEntry, UUID> {

    @Query("select w from WeightEntry w where w.userId = :userId and w.entryDate = :date")
    Optional<WeightEntry> findForDate(@Param("userId") UUID userId, @Param("date") LocalDate date);

    @Query("select w from WeightEntry w where w.id = :id and w.userId = :userId")
    Optional<WeightEntry> findOwned(@Param("id") UUID id, @Param("userId") UUID userId);

    /** Newest first; pass PageRequest.of(0, 1) for "the latest". */
    @Query("select w from WeightEntry w where w.userId = :userId order by w.entryDate desc")
    List<WeightEntry> newestFirst(@Param("userId") UUID userId, Pageable page);

    @Query("select w from WeightEntry w where w.userId = :userId and w.entryDate < :date order by w.entryDate desc")
    List<WeightEntry> before(@Param("userId") UUID userId, @Param("date") LocalDate date, Pageable page);

    @Query("select w from WeightEntry w where w.userId = :userId and w.entryDate >= :from and w.entryDate <= :to "
            + "order by w.entryDate asc")
    List<WeightEntry> between(@Param("userId") UUID userId, @Param("from") LocalDate from, @Param("to") LocalDate to);

    @Query("select w from WeightEntry w where w.userId = :userId and w.entryDate >= :from order by w.entryDate asc")
    List<WeightEntry> since(@Param("userId") UUID userId, @Param("from") LocalDate from);
}