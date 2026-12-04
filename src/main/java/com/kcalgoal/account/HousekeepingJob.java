package com.kcalgoal.account;

import java.time.Instant;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Runs the clean-up once a night (03:30 server time by default). */
@Component
public class HousekeepingJob {

    private final AccountPurger purger;

    public HousekeepingJob(AccountPurger purger) {
        this.purger = purger;
    }

    @Scheduled(cron = "${kcalgoal.housekeeping.cron:0 30 3 * * *}")
    public void nightly() {
        purger.runOnce(Instant.now());
    }
}
