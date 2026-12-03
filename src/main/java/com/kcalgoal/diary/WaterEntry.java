package com.kcalgoal.diary;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "water_entries")
public class WaterEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private UUID userId;

    @Column(nullable = false)
    private LocalDate entryDate;

    @Column(nullable = false)
    private int ml;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    protected WaterEntry() {
        // for JPA
    }

    public WaterEntry(UUID userId, LocalDate entryDate, int ml) {
        this.userId = userId;
        this.entryDate = entryDate;
        this.ml = ml;
    }

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getUserId() { return userId; }
    public LocalDate getEntryDate() { return entryDate; }
    public int getMl() { return ml; }
    public Instant getCreatedAt() { return createdAt; }
}