package com.kcalgoal.support;

import jakarta.validation.constraints.Size;

public final class SupportDtos {

    private SupportDtos() {}

    public record View(String email, String phone, String hours, String website) {
        static View of(SupportInfo s) {
            return new View(s.getEmail(), s.getPhone(), s.getHours(), s.getWebsite());
        }
    }

    /** Send only what changes. An empty string clears phone, hours or website. */
    public record UpdateRequest(
            @Size(max = 254, message = "Keep the email under 254 characters.") String email,
            @Size(max = 40, message = "Keep the phone number under 40 characters.") String phone,
            @Size(max = 120, message = "Keep the hours under 120 characters.") String hours,
            @Size(max = 200, message = "Keep the website under 200 characters.") String website) {}
}
