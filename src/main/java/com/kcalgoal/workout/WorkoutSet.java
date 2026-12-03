package com.kcalgoal.workout;

import com.kcalgoal.goal.MuscleGroup;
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

/** One set: some repetitions of one exercise at one weight. The exercise name is copied in. */
@Entity
@Table(name = "workout_sets")
public class WorkoutSet {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private UUID workoutId;

    @Column(nullable = false)
    private UUID userId;

    @Column(nullable = false)
    private UUID exerciseId;

    @Column(nullable = false)
    private String exerciseName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MuscleGroup muscleGroup;

    /** Order inside the workout, starting at 1. */
    @Column(nullable = false)
    private int seq;

    /** Which set of this exercise inside the workout (1st, 2nd...). */
    @Column(nullable = false)
    private int setNumber;

    @Column(nullable = false)
    private BigDecimal weightKg;

    @Column(nullable = false)
    private int reps;

    @Column(nullable = false)
    private LocalDate performedOn;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    protected WorkoutSet() {
        // for JPA
    }

    public WorkoutSet(UUID workoutId, UUID userId, UUID exerciseId, String exerciseName, MuscleGroup muscleGroup,
                      int seq, int setNumber, BigDecimal weightKg, int reps, LocalDate performedOn) {
        this.workoutId = workoutId;
        this.userId = userId;
        this.exerciseId = exerciseId;
        this.exerciseName = exerciseName;
        this.muscleGroup = muscleGroup;
        this.seq = seq;
        this.setNumber = setNumber;
        this.weightKg = weightKg;
        this.reps = reps;
        this.performedOn = performedOn;
    }

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getWorkoutId() { return workoutId; }
    public UUID getUserId() { return userId; }
    public UUID getExerciseId() { return exerciseId; }
    public String getExerciseName() { return exerciseName; }
    public MuscleGroup getMuscleGroup() { return muscleGroup; }
    public int getSeq() { return seq; }
    public int getSetNumber() { return setNumber; }
    public BigDecimal getWeightKg() { return weightKg; }
    public int getReps() { return reps; }
    public LocalDate getPerformedOn() { return performedOn; }
    public Instant getCreatedAt() { return createdAt; }
}
