package com.kcalgoal.notification;

import java.time.Instant;
import java.time.LocalTime;

public final class NotificationDtos {

    private NotificationDtos() {}

    /**
     * Send only what changes. consent = true records that the person agreed to reminders (needed the first
     * time anything is switched on). consent = false withdraws it and switches everything off.
     */
    public record UpdateRequest(Boolean bedtimeReminder, LocalTime bedtimeTime, Boolean mealReminders,
                                Boolean weeklyTips, Boolean consent) {}

    public record View(boolean bedtimeReminder, LocalTime bedtimeTime, boolean mealReminders, boolean weeklyTips,
                       boolean consentGiven, Instant consentGivenAt) {
        static View of(NotificationPreference p) {
            return new View(p.isBedtimeReminder(), p.getBedtimeTime(), p.isMealReminders(), p.isWeeklyTips(),
                    p.getConsentGivenAt() != null, p.getConsentGivenAt());
        }
    }
}
