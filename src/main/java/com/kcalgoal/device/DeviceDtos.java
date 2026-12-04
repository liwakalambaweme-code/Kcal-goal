package com.kcalgoal.device;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class DeviceDtos {

    private DeviceDtos() {}

    public record RegisterDeviceRequest(
            @NotBlank(message = "Give the device a name.") @Size(max = 60, message = "Keep the name under 60 characters.") String name,
            @NotNull(message = "Choose the platform.") Platform platform) {}

    public record DeviceView(String id, String name, Platform platform, boolean primary, Instant createdAt,
                             Instant lastSeenAt) {
        static DeviceView of(Device d) {
            return new DeviceView(d.getId().toString(), d.getName(), d.getPlatform(), d.isPrimaryDevice(),
                    d.getCreatedAt(), d.getLastSeenAt());
        }
    }

    /** steps is the day's TOTAL so far (for example from Apple Health), not an addition. */
    public record StepsRequest(
            @NotNull(message = "Choose the device.") UUID deviceId,
            LocalDate date,
            @NotNull(message = "Enter the step count.") Integer steps,
            Boolean confirmUnusual) {}

    /** counted is false when the report came from a device that is not the primary one. */
    public record StepsResponse(String deviceId, LocalDate date, int steps, boolean counted, String message) {}

    public record DaySteps(LocalDate date, int steps, BigDecimal distanceKm, int walkingKcal,
                           boolean usedDefaultBody) {}

    public record StepHistory(int days, List<DaySteps> entries) {}
}
