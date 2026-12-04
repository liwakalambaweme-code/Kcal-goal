package com.kcalgoal.sleep;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** One night's sleep. wakeTime is empty while the person is still asleep (or has not logged waking up). */
@Entity
@Table(name = "sleep_entries")
public class SleepEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private UUID userId;

    @Column(nullable = false)
    private Instant bedtime;

    private Instant wakeTime;

    /** MANUAL (typed in) or INFERRED (first phone pickup of the morning). */
    private String wakeSource;

    /** The day the person woke up, in their own time zone. */
    private LocalDate sleepDate;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    protected SleepEntry() {
        // for JPA
    }

    public SleepEntry(UUID userId, Instant bedtime) {
        this.userId = userId;
        this.bedtime = bedtime;
    }

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
    }

    public void wake(Instant wakeTime, String source, LocalDate date) {
        this.wakeTime = wakeTime;
        this.wakeSource = source;
        this.sleepDate = date;
    }

    public Integer durationMinutes() {
        return wakeTime == null ? null : (int) Duration.between(bedtime, wakeTime).toMinutes();
    }

    public UUID getId() { return id; }
    public UUID getUserId() { return userId; }
    public Instant getBedtime() { return bedtime; }
    public Instant getWakeTime() { return wakeTime; }
    public String getWakeSource() { return wakeSource; }
    public LocalDate getSleepDate() { return sleepDate; }
    public Instant getCreatedAt() { return createdAt; }
}
