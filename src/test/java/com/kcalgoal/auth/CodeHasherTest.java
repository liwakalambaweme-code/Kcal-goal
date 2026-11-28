package com.kcalgoal.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.kcalgoal.verification.CodeHasher;
import com.kcalgoal.verification.VerificationProperties;
import java.time.Duration;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class CodeHasherTest {

    private final CodeHasher hasher = new CodeHasher(new VerificationProperties(
            Duration.ofMinutes(10), 5, Duration.ofSeconds(60), 5, "unit-test-secret-unit-test-secret-12"));

    @Test
    void codesAreSixDigits() {
        for (int i = 0; i < 200; i++) {
            assertTrue(hasher.newCode().matches("\\d{6}"));
        }
    }

    @Test
    void hashIs64HexCharsAndRepeatable() {
        UUID id = UUID.randomUUID();
        String h = hasher.hash(id, "123456");
        assertEquals(64, h.length());
        assertEquals(h, hasher.hash(id, "123456"));
    }

    @Test
    void sameCodeHashesDifferentlyForDifferentUsers() {
        assertNotEquals(hasher.hash(UUID.randomUUID(), "123456"), hasher.hash(UUID.randomUUID(), "123456"));
    }

    @Test
    void matchesOnlyTheRightCode() {
        UUID id = UUID.randomUUID();
        String h = hasher.hash(id, "123456");
        assertTrue(hasher.matches(id, "123456", h));
        assertFalse(hasher.matches(id, "654321", h));
    }
}