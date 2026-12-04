package com.kcalgoal.device;

import com.kcalgoal.common.CurrentUser;
import com.kcalgoal.session.SessionUser;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class DeviceController {

    private final DeviceService devices;
    private final StepService steps;

    public DeviceController(DeviceService devices, StepService steps) {
        this.devices = devices;
        this.steps = steps;
    }

    @PostMapping("/devices")
    @ResponseStatus(HttpStatus.CREATED)
    public DeviceDtos.DeviceView register(@CurrentUser SessionUser user, @Valid @RequestBody DeviceDtos.RegisterDeviceRequest req) {
        return devices.register(user.userId(), req);
    }

    @GetMapping("/devices")
    public List<DeviceDtos.DeviceView> list(@CurrentUser SessionUser user) {
        return devices.list(user.userId());
    }

    @PutMapping("/devices/{id}/primary")
    public DeviceDtos.DeviceView makePrimary(@CurrentUser SessionUser user, @PathVariable UUID id) {
        return devices.makePrimary(user.userId(), id);
    }

    @DeleteMapping("/devices/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(@CurrentUser SessionUser user, @PathVariable UUID id) {
        devices.remove(user.userId(), id);
    }

    /** A device reports the day's step total. */
    @PostMapping("/steps")
    public DeviceDtos.StepsResponse report(@CurrentUser SessionUser user, @Valid @RequestBody DeviceDtos.StepsRequest req) {
        return steps.report(user.userId(), req);
    }

    /** Counted steps for one day (default today). */
    @GetMapping("/steps")
    public DeviceDtos.DaySteps day(@CurrentUser SessionUser user,
                                   @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return steps.day(user.userId(), date);
    }

    @GetMapping("/steps/history")
    public DeviceDtos.StepHistory history(@CurrentUser SessionUser user, @RequestParam(required = false) Integer days) {
        return steps.history(user.userId(), days);
    }
}
