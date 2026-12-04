package com.kcalgoal.device;

import com.kcalgoal.common.ApiException;
import com.kcalgoal.profile.UserClock;
import com.kcalgoal.profile.UserProfileRepository;
import com.kcalgoal.weight.WeightEntry;
import com.kcalgoal.weight.WeightEntryRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Daily steps. Only the primary device counts, so two phones never add up to double steps. */
@Service
public class StepService {

    static final int MAX_STEPS = 100_000;
    static final int ASK_ABOVE_STEPS = 60_000;
    private static final LocalDate EARLIEST = LocalDate.of(2020, 1, 1);

    private final DeviceService deviceService;
    private final DeviceRepository devices;
    private final StepEntryRepository steps;
    private final UserProfileRepository profiles;
    private final WeightEntryRepository weights;
    private final UserClock clock;

    public StepService(DeviceService deviceService, DeviceRepository devices, StepEntryRepository steps,
                       UserProfileRepository profiles, WeightEntryRepository weights, UserClock clock) {
        this.deviceService = deviceService;
        this.devices = devices;
        this.steps = steps;
        this.profiles = profiles;
        this.weights = weights;
        this.clock = clock;
    }

    @Transactional
    public DeviceDtos.StepsResponse report(UUID userId, DeviceDtos.StepsRequest r) {
        Device device = deviceService.owned(userId, r.deviceId());
        LocalDate today = clock.today(userId);
        LocalDate day = r.date() == null ? today : r.date();
        if (day.isAfter(today)) {
            throw ApiException.invalidField("date", "The date cannot be in the future.");
        }
        if (day.isBefore(EARLIEST)) {
            throw ApiException.invalidField("date", "That date is too far in the past.");
        }
        int count = r.steps();
        if (count < 0 || count > MAX_STEPS) {
            throw ApiException.invalidField("steps", "Choose a step count between 0 and 100000.");
        }
        if (!Boolean.TRUE.equals(r.confirmUnusual()) && count > ASK_ABOVE_STEPS) {
            throw ApiException.confirmationRequired("steps", count + " steps in one day is a lot. Are you sure?");
        }
        StepEntry entry = steps.findForDay(device.getId(), day).orElseGet(() -> new StepEntry(userId, device.getId(), day, count));
        entry.setSteps(count);
        steps.save(entry);
        device.seen(Instant.now());
        devices.save(device);
        boolean counted = device.isPrimaryDevice();
        return new DeviceDtos.StepsResponse(device.getId().toString(), day, count, counted,
                counted ? "Counted." : "Saved, but not counted: this is not your primary device.");
    }

    /** The counted steps for a day (0 when the primary device has not reported yet). */
    @Transactional(readOnly = true)
    public DeviceDtos.DaySteps day(UUID userId, LocalDate date) {
        LocalDate day = date == null ? clock.today(userId) : date;
        Body body = body(userId);
        int count = devices.findPrimary(userId)
                .flatMap(p -> steps.findForDay(p.getId(), day)).map(StepEntry::getSteps).orElse(0);
        return view(day, count, body);
    }

    /** One entry per day that has steps, oldest first. ?days=7 (1 to 90). */
    @Transactional(readOnly = true)
    public DeviceDtos.StepHistory history(UUID userId, Integer days) {
        int n = days == null ? 7 : days;
        if (n < 1 || n > 90) {
            throw ApiException.invalidField("days", "Choose between 1 and 90 days.");
        }
        LocalDate today = clock.today(userId);
        Optional<Device> primary = devices.findPrimary(userId);
        List<DeviceDtos.DaySteps> out = new ArrayList<>();
        if (primary.isPresent()) {
            Body body = body(userId);
            for (StepEntry e : steps.range(primary.get().getId(), today.minusDays(n - 1L), today)) {
                out.add(view(e.getEntryDate(), e.getSteps(), body));
            }
        }
        return new DeviceDtos.StepHistory(n, out);
    }

    private record Body(double heightCm, double weightKg, boolean defaulted) {}

    private Body body(UUID userId) {
        BigDecimal height = profiles.findById(userId).map(p -> p.getHeightCm()).orElse(null);
        BigDecimal weight = weights.newestFirst(userId, PageRequest.of(0, 1)).stream().findFirst()
                .map(WeightEntry::getWeightKg).orElse(null);
        boolean defaulted = height == null || weight == null;
        return new Body(height == null ? WalkingMath.DEFAULT_HEIGHT_CM : height.doubleValue(),
                weight == null ? WalkingMath.DEFAULT_WEIGHT_KG : weight.doubleValue(), defaulted);
    }

    private static DeviceDtos.DaySteps view(LocalDate day, int count, Body body) {
        double km = WalkingMath.distanceKm(count, body.heightCm());
        int kcal = (int) Math.round(WalkingMath.netKcal(km, body.weightKg()));
        return new DeviceDtos.DaySteps(day, count, BigDecimal.valueOf(km).setScale(2, RoundingMode.HALF_UP), kcal,
                body.defaulted());
    }
}
