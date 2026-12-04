package com.kcalgoal.device;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** The day's step total reported by one device (the latest report replaces the earlier one). */
@Entity
@Table(name = "step_entries")
public class StepEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private UUID userId;

    @Column(nullable = false)
    private UUID deviceId;

    @Column(nullable = false)
    private LocalDate entryDate;

    @Column(nullable = false)
    private int steps;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    protected StepEntry() {
        // for JPA
    }

    public StepEntry(UUID userId, UUID deviceId, LocalDate entryDate, int steps) {
        this.userId = userId;
        this.deviceId = deviceId;
        this.entryDate = entryDate;
        this.steps = steps;
    }

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
        updatedAt = createdAt;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }

    public void setSteps(int steps) { this.steps = steps; }

    public UUID getId() { return id; }
    public UUID getUserId() { return userId; }
    public UUID getDeviceId() { return deviceId; }
    public LocalDate getEntryDate() { return entryDate; }
    public int getSteps() { return steps; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
