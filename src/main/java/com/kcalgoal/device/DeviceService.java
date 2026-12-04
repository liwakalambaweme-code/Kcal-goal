package com.kcalgoal.device;

import com.kcalgoal.common.ApiException;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DeviceService {

    static final int MAX_DEVICES = 5;

    private final DeviceRepository devices;

    public DeviceService(DeviceRepository devices) {
        this.devices = devices;
    }

    /** The first device becomes the primary one automatically. */
    @Transactional
    public DeviceDtos.DeviceView register(UUID userId, DeviceDtos.RegisterDeviceRequest r) {
        long count = devices.countByUserId(userId);
        if (count >= MAX_DEVICES) {
            throw ApiException.conflict("DEVICE_LIMIT", "You can register at most " + MAX_DEVICES + " devices.");
        }
        Device d = devices.save(new Device(userId, r.name().trim(), r.platform(), count == 0));
        return DeviceDtos.DeviceView.of(d);
    }

    @Transactional(readOnly = true)
    public List<DeviceDtos.DeviceView> list(UUID userId) {
        return devices.forUser(userId).stream().map(DeviceDtos.DeviceView::of).toList();
    }

    /** Makes this device the one whose steps count. The old primary stops counting at once. */
    @Transactional
    public DeviceDtos.DeviceView makePrimary(UUID userId, UUID deviceId) {
        Device target = owned(userId, deviceId);
        if (!target.isPrimaryDevice()) {
            devices.findPrimary(userId).ifPresent(old -> {
                old.setPrimaryDevice(false);
                devices.saveAndFlush(old);   // flush first: only one primary may exist at any moment
            });
            target.setPrimaryDevice(true);
            devices.save(target);
        }
        return DeviceDtos.DeviceView.of(target);
    }

    /** Removing the primary device promotes the most recently active other device (if there is one). */
    @Transactional
    public void remove(UUID userId, UUID deviceId) {
        Device d = owned(userId, deviceId);
        boolean wasPrimary = d.isPrimaryDevice();
        devices.delete(d);
        devices.flush();
        if (wasPrimary) {
            devices.forUser(userId).stream()
                    .max(Comparator.comparing((Device x) -> x.getLastSeenAt() == null ? x.getCreatedAt() : x.getLastSeenAt()))
                    .ifPresent(next -> {
                        next.setPrimaryDevice(true);
                        devices.save(next);
                    });
        }
    }

    Device owned(UUID userId, UUID deviceId) {
        return devices.findOwned(deviceId, userId)
                .orElseThrow(() -> ApiException.notFound("DEVICE_NOT_FOUND", "That device was not found."));
    }
}
