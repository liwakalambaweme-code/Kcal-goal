package com.kcalgoal.workout;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** One workout: either typed in afterwards (COMPLETED straight away) or run live with a timer. */
@Entity
@Table(name = "workouts")
public class Workout {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private UUID userId;

    private String title;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private WorkoutStatus status;

    @Column(nullable = false)
    private LocalDate workoutDate;

    @Column(nullable = false)
    private Instant startedAt;

    private Instant pausedAt;

    @Column(nullable = false)
    private int pausedSeconds;

    private Instant endedAt;

    private Integer durationSeconds;

    private String notes;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    protected Workout() {
        // for JPA
    }

    private Workout(UUID userId, String title, WorkoutStatus status, LocalDate date, Instant startedAt) {
        this.userId = userId;
        this.title = title;
        this.status = status;
        this.workoutDate = date;
        this.startedAt = startedAt;
    }

    public static Workout live(UUID userId, String title, LocalDate date, Instant now) {
        return new Workout(userId, title, WorkoutStatus.ACTIVE, date, now);
    }

    /** A workout typed in afterwards. durationSeconds may be null when the person did not say. */
    public static Workout manual(UUID userId, String title, String notes, LocalDate date, Instant startedAt,
                                 Integer durationSeconds) {
        Workout w = new Workout(userId, title, WorkoutStatus.COMPLETED, date, startedAt);
        w.notes = notes;
        w.durationSeconds = durationSeconds;
        if (durationSeconds != null) {
            w.endedAt = startedAt.plusSeconds(durationSeconds);
        }
        return w;
    }

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
    }

    public void pause(Instant now) {
        this.pausedAt = now;
        this.status = WorkoutStatus.PAUSED;
    }

    public void resume(Instant now) {
        this.pausedSeconds += (int) Math.max(0, java.time.Duration.between(pausedAt, now).getSeconds());
        this.pausedAt = null;
        this.status = WorkoutStatus.ACTIVE;
    }

    public void finish(Instant now) {
        this.durationSeconds = (int) WorkoutMath.elapsedSeconds(startedAt, pausedAt, pausedSeconds, now);
        this.endedAt = pausedAt != null ? pausedAt : now;
        this.pausedAt = null;
        this.status = WorkoutStatus.COMPLETED;
    }

    public boolean isOpen() {
        return status == WorkoutStatus.ACTIVE || status == WorkoutStatus.PAUSED;
    }

    public UUID getId() { return id; }
    public UUID getUserId() { return userId; }
    public String getTitle() { return title; }
    public WorkoutStatus getStatus() { return status; }
    public LocalDate getWorkoutDate() { return workoutDate; }
    public Instant getStartedAt() { return startedAt; }
    public Instant getPausedAt() { return pausedAt; }
    public int getPausedSeconds() { return pausedSeconds; }
    public Instant getEndedAt() { return endedAt; }
    public Integer getDurationSeconds() { return durationSeconds; }
    public String getNotes() { return notes; }
    public Instant getCreatedAt() { return createdAt; }
}
