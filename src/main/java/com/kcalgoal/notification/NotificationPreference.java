package com.kcalgoal.notification;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalTime;
import java.util.UUID;

/** What the person agreed to be reminded about. Nothing is sent until they have given consent. */
@Entity
@Table(name = "notification_preferences")
public class NotificationPreference {

    @Id
    private UUID userId;

    @Column(nullable = false)
    private boolean bedtimeReminder;

    private LocalTime bedtimeTime;

    @Column(nullable = false)
    private boolean mealReminders;

    @Column(nullable = false)
    private boolean weeklyTips;

    private Instant consentGivenAt;

    @Column(nullable = false)
    private Instant updatedAt;

    protected NotificationPreference() {
        // for JPA
    }

    public NotificationPreference(UUID userId) {
        this.userId = userId;
    }

    @PrePersist
    @PreUpdate
    void touch() {
        updatedAt = Instant.now();
    }

    public boolean anyEnabled() {
        return bedtimeReminder || mealReminders || weeklyTips;
    }

    public void disableAll() {
        bedtimeReminder = false;
        mealReminders = false;
        weeklyTips = false;
    }

    public UUID getUserId() { return userId; }
    public boolean isBedtimeReminder() { return bedtimeReminder; }
    public LocalTime getBedtimeTime() { return bedtimeTime; }
    public boolean isMealReminders() { return mealReminders; }
    public boolean isWeeklyTips() { return weeklyTips; }
    public Instant getConsentGivenAt() { return consentGivenAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    public void setBedtimeReminder(boolean v) { this.bedtimeReminder = v; }
    public void setBedtimeTime(LocalTime v) { this.bedtimeTime = v; }
    public void setMealReminders(boolean v) { this.mealReminders = v; }
    public void setWeeklyTips(boolean v) { this.weeklyTips = v; }
    public void setConsentGivenAt(Instant v) { this.consentGivenAt = v; }
}
