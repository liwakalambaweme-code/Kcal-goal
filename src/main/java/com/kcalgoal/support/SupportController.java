package com.kcalgoal.support;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/support")
public class SupportController {

    private final SupportService service;

    public SupportController(SupportService service) {
        this.service = service;
    }

    /** Public: anyone (even logged out) can see how to reach support. */
    @GetMapping
    public SupportDtos.View get() {
        return service.get();
    }

    /** Admin only: send the key in the X-Admin-Key header. */
    @PutMapping
    public SupportDtos.View update(@RequestHeader(value = "X-Admin-Key", required = false) String adminKey,
                                   @Valid @RequestBody SupportDtos.UpdateRequest req) {
        return service.update(adminKey, req);
    }
}
