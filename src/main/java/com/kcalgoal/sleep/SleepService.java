package com.kcalgoal.sleep;

import com.kcalgoal.common.ApiException;
import com.kcalgoal.profile.UserClock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SleepService {

    static final Duration MAX_SLEEP = Duration.ofHours(20);
    private static final Duration CLOCK_SLACK = Duration.ofMinutes(5);

    private final SleepRepository sleeps;
    private final UserClock clock;

    public SleepService(SleepRepository sleeps, UserClock clock) {
        this.sleeps = sleeps;
        this.clock = clock;
    }

    /** Log going to bed (and, optionally, waking up in the same request). */
    @Transactional
    public SleepDtos.SleepView log(UUID userId, SleepDtos.SleepRequest r) {
        Instant now = Instant.now();
        if (r.bedtime().isAfter(now.plus(CLOCK_SLACK))) {
            throw ApiException.invalidField("bedtime", "The bedtime cannot be in the future.");
        }
        if (r.wakeTime() == null && sleeps.findOpen(userId).isPresent()) {
            throw ApiException.conflict("SLEEP_ALREADY_OPEN",
                    "You already logged going to bed. Log waking up first.");
        }
        SleepEntry entry = new SleepEntry(userId, r.bedtime());
        if (r.wakeTime() != null) {
            checkWake(r.bedtime(), r.wakeTime(), now);
            entry.wake(r.wakeTime(), "MANUAL", localDate(userId, r.wakeTime()));
        }
        return SleepDtos.SleepView.of(sleeps.save(entry));
    }

    /** Log waking up. The wake time can be typed in, or inferred from the first phone pickup. */
    @Transactional
    public SleepDtos.SleepView wake(UUID userId, SleepDtos.WakeRequest r) {
        Instant now = Instant.now();
        SleepEntry open = sleeps.findOpen(userId)
                .orElseThrow(() -> ApiException.notFound("NO_OPEN_SLEEP", "There is no bedtime waiting for a wake-up time."));
        Instant wake = r == null || r.wakeTime() == null ? now : r.wakeTime();
        checkWake(open.getBedtime(), wake, now);
        boolean inferred = r != null && Boolean.TRUE.equals(r.inferredFromPhonePickup());
        open.wake(wake, inferred ? "INFERRED" : "MANUAL", localDate(userId, wake));
        return SleepDtos.SleepView.of(sleeps.save(open));
    }

    @Transactional(readOnly = true)
    public SleepDtos.SleepSummary summary(UUID userId, Integer days) {
        int n = days == null ? 7 : days;
        if (n < 1 || n > 90) {
            throw ApiException.invalidField("days", "Choose between 1 and 90 days.");
        }
        LocalDate from = clock.today(userId).minusDays(n - 1L);
        List<SleepEntry> list = sleeps.since(userId, from);
        List<SleepDtos.SleepView> views = list.stream().map(SleepDtos.SleepView::of).toList();
        if (list.isEmpty()) {
            return new SleepDtos.SleepSummary(n, 0, null, null, null, views);
        }
        int sum = 0;
        int min = Integer.MAX_VALUE;
        int max = 0;
        for (SleepEntry s : list) {
            int m = s.durationMinutes();
            sum += m;
            min = Math.min(min, m);
            max = Math.max(max, m);
        }
        return new SleepDtos.SleepSummary(n, list.size(), Math.round((float) sum / list.size()), min, max, views);
    }

    @Transactional
    public void delete(UUID userId, UUID id) {
        sleeps.delete(sleeps.findOwned(id, userId)
                .orElseThrow(() -> ApiException.notFound("SLEEP_NOT_FOUND", "That sleep entry was not found.")));
    }

    private LocalDate localDate(UUID userId, Instant at) {
        return at.atZone(clock.zone(userId)).toLocalDate();
    }

    private static void checkWake(Instant bedtime, Instant wake, Instant now) {
        if (wake.isAfter(now.plus(CLOCK_SLACK))) {
            throw ApiException.invalidField("wakeTime", "The wake-up time cannot be in the future.");
        }
        if (!wake.isAfter(bedtime)) {
            throw ApiException.invalidField("wakeTime", "The wake-up time must be after the bedtime.");
        }
        if (Duration.between(bedtime, wake).compareTo(MAX_SLEEP) > 0) {
            throw ApiException.invalidField("wakeTime", "That is more than 20 hours of sleep. Please check the times.");
        }
    }
}
