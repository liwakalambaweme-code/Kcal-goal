package com.kcalgoal.achievement;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** A weight milestone, awarded only from recorded weight entries. */
@Entity
@Table(name = "achievements")
public class Achievement {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private UUID userId;

    @Column(nullable = false)
    private UUID goalId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AchievementType type;

    private BigDecimal milestoneKg;

    private UUID weightEntryId;

    @Column(nullable = false)
    private BigDecimal weightKg;

    @Column(nullable = false)
    private LocalDate achievedOn;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    protected Achievement() {
        // for JPA
    }

    public Achievement(UUID userId, UUID goalId, AchievementType type, BigDecimal milestoneKg,
                       UUID weightEntryId, BigDecimal weightKg, LocalDate achievedOn) {
        this.userId = userId;
        this.goalId = goalId;
        this.type = type;
        this.milestoneKg = milestoneKg;
        this.weightEntryId = weightEntryId;
        this.weightKg = weightKg;
        this.achievedOn = achievedOn;
    }

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getUserId() { return userId; }
    public UUID getGoalId() { return goalId; }
    public AchievementType getType() { return type; }
    public BigDecimal getMilestoneKg() { return milestoneKg; }
    public UUID getWeightEntryId() { return weightEntryId; }
    public BigDecimal getWeightKg() { return weightKg; }
    public LocalDate getAchievedOn() { return achievedOn; }
}