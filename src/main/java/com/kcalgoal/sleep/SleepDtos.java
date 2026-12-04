package com.kcalgoal.sleep;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class SleepDtos {

    private SleepDtos() {}

    /** wakeTime may be left out when the person is going to bed now and will log waking up later. */
    public record SleepRequest(@NotNull(message = "Enter the bedtime.") Instant bedtime, Instant wakeTime) {}

    /** wakeTime defaults to now. inferredFromPhonePickup = true when the app guessed it from the first pickup. */
    public record WakeRequest(Instant wakeTime, Boolean inferredFromPhonePickup) {}

    public record SleepView(String id, Instant bedtime, Instant wakeTime, String wakeSource, LocalDate sleepDate,
                            Integer durationMinutes) {
        static SleepView of(SleepEntry s) {
            return new SleepView(s.getId().toString(), s.getBedtime(), s.getWakeTime(), s.getWakeSource(),
                    s.getSleepDate(), s.durationMinutes());
        }
    }

    public record SleepSummary(int days, int nights, Integer averageMinutes, Integer shortestMinutes,
                               Integer longestMinutes, List<SleepView> entries) {}
}
