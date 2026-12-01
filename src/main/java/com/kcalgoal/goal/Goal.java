package com.kcalgoal.goal;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.EnumSet;
import java.util.Set;
import java.util.UUID;

/** A fitness objective. Changing goals ends the old one (kept as history) and starts a new one. */
@Entity
@Table(name = "goals")
public class Goal {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private UUID userId;

    @Enumerated(EnumType.STRING)
    private WeightObjective weightObjective;

    @Column(nullable = false)
    private boolean buildMuscle;

    private BigDecimal startWeightKg;

    private BigDecimal targetWeightKg;

    private BigDecimal weeklyRateKg;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private GoalStatus status = GoalStatus.ACTIVE;

    @Column(nullable = false)
    private Instant startedAt;

    private Instant endedAt;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "goal_muscle_focus", joinColumns = @JoinColumn(name = "goal_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "muscle_group")
    private Set<MuscleGroup> muscleFocus = EnumSet.noneOf(MuscleGroup.class);

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    protected Goal() {
        // for JPA
    }

    public Goal(UUID userId, WeightObjective weightObjective, boolean buildMuscle, Set<MuscleGroup> muscleFocus,
                BigDecimal startWeightKg, BigDecimal targetWeightKg, BigDecimal weeklyRateKg, Instant now) {
        this.userId = userId;
        this.weightObjective = weightObjective;
        this.buildMuscle = buildMuscle;
        this.muscleFocus = muscleFocus.isEmpty() ? EnumSet.noneOf(MuscleGroup.class) : EnumSet.copyOf(muscleFocus);
        this.startWeightKg = startWeightKg;
        this.targetWeightKg = targetWeightKg;
        this.weeklyRateKg = weeklyRateKg;
        this.startedAt = now;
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
    public WeightObjective getWeightObjective() { return weightObjective; }
    public boolean isBuildMuscle() { return buildMuscle; }
    public BigDecimal getStartWeightKg() { return startWeightKg; }
    public BigDecimal getTargetWeightKg() { return targetWeightKg; }
    public BigDecimal getWeeklyRateKg() { return weeklyRateKg; }
    public GoalStatus getStatus() { return status; }
    public Instant getStartedAt() { return startedAt; }
    public Instant getEndedAt() { return endedAt; }
    public Set<MuscleGroup> getMuscleFocus() { return muscleFocus; }
    public Instant getCreatedAt() { return createdAt; }

    public void setStartWeightKg(BigDecimal startWeightKg) { this.startWeightKg = startWeightKg; }

    public void end(GoalStatus newStatus, Instant now) {
        this.status = newStatus;
        this.endedAt = now;
    }
}