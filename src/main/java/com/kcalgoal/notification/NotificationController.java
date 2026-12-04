package com.kcalgoal.notification;

import com.kcalgoal.common.CurrentUser;
import com.kcalgoal.session.SessionUser;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/notifications/preferences")
public class NotificationController {

    private final NotificationService service;

    public NotificationController(NotificationService service) {
        this.service = service;
    }

    @GetMapping
    public NotificationDtos.View get(@CurrentUser SessionUser user) {
        return service.get(user.userId());
    }

    @PutMapping
    public NotificationDtos.View update(@CurrentUser SessionUser user, @RequestBody NotificationDtos.UpdateRequest req) {
        return service.update(user.userId(), req);
    }
}
