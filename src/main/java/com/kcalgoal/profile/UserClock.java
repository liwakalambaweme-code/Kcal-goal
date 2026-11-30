package com.kcalgoal.profile;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.UUID;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** "What day is it for this person?" Days are cut by the person's own time zone (default Lusaka). */
@Component
public class UserClock {

    public static final ZoneId DEFAULT_ZONE = ZoneId.of("Africa/Lusaka");

    private final UserProfileRepository profiles;

    public UserClock(UserProfileRepository profiles) {
        this.profiles = profiles;
    }

    @Transactional(readOnly = true)
    public ZoneId zone(UUID userId) {
        return profiles.findById(userId).map(p -> {
            try {
                return ZoneId.of(p.getTimeZone());
            } catch (DateTimeException e) {
                return DEFAULT_ZONE;
            }
        }).orElse(DEFAULT_ZONE);
    }

    @Transactional(readOnly = true)
    public LocalDate today(UUID userId) {
        return LocalDate.now(zone(userId));
    }
}