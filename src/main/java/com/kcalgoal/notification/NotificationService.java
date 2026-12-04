package com.kcalgoal.notification;

import com.kcalgoal.common.ApiException;
import java.time.Instant;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificationService {

    private final NotificationPreferenceRepository prefs;

    public NotificationService(NotificationPreferenceRepository prefs) {
        this.prefs = prefs;
    }

    @Transactional(readOnly = true)
    public NotificationDtos.View get(UUID userId) {
        return NotificationDtos.View.of(prefs.findById(userId).orElseGet(() -> new NotificationPreference(userId)));
    }

    @Transactional
    public NotificationDtos.View update(UUID userId, NotificationDtos.UpdateRequest r) {
        NotificationPreference p = prefs.findById(userId).orElseGet(() -> new NotificationPreference(userId));

        if (Boolean.FALSE.equals(r.consent())) {
            // withdrawing consent switches every reminder off and forgets the agreement
            p.disableAll();
            p.setConsentGivenAt(null);
            return NotificationDtos.View.of(prefs.save(p));
        }
        if (r.bedtimeReminder() != null) p.setBedtimeReminder(r.bedtimeReminder());
        if (r.bedtimeTime() != null) p.setBedtimeTime(r.bedtimeTime());
        if (r.mealReminders() != null) p.setMealReminders(r.mealReminders());
        if (r.weeklyTips() != null) p.setWeeklyTips(r.weeklyTips());

        if (p.isBedtimeReminder() && p.getBedtimeTime() == null) {
            throw ApiException.invalidField("bedtimeTime", "Choose the time for the bedtime reminder.");
        }
        if (p.anyEnabled() && p.getConsentGivenAt() == null) {
            if (!Boolean.TRUE.equals(r.consent())) {
                throw ApiException.fieldError(org.springframework.http.HttpStatus.CONFLICT, "CONSENT_REQUIRED", "consent",
                        "Please agree to receive reminders first.");
            }
            p.setConsentGivenAt(Instant.now());
        }
        return NotificationDtos.View.of(prefs.save(p));
    }
}
