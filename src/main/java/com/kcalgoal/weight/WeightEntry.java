package com.kcalgoal.weight;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** One weigh-in. A person has at most one per day; saving again that day replaces it. */
@Entity
@Table(name = "weight_entries")
public class WeightEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private UUID userId;

    @Column(nullable = false)
    private LocalDate entryDate;

    @Column(nullable = false)
    private BigDecimal weightKg;

    private String note;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private WeightSource source = WeightSource.MANUAL;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    protected WeightEntry() {
        // for JPA
    }

    public WeightEntry(UUID userId, LocalDate entryDate, BigDecimal weightKg, String note, WeightSource source) {
        this.userId = userId;
        this.entryDate = entryDate;
        this.weightKg = weightKg;
        this.note = note;
        this.source = source;
    }

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getUserId() { return userId; }
    public LocalDate getEntryDate() { return entryDate; }
    public BigDecimal getWeightKg() { return weightKg; }
    public String getNote() { return note; }
    public WeightSource getSource() { return source; }
    public Instant getCreatedAt() { return createdAt; }

    public void replaceWith(BigDecimal weightKg, String note, WeightSource source) {
        this.weightKg = weightKg;
        this.note = note;
        this.source = source;
    }
}