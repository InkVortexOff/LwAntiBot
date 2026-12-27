package ru.decryptovsky.lwantibot.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CaptchaPolicyTest {

    private static final long MINUTE = 60_000L;
    private final CaptchaPolicy policy = new CaptchaPolicy();

    @Test
    void disabledNeverRequires() {
        assertFalse(policy.requires(false, false, 0L, 10_000_000L, 60));
    }

    @Test
    void bypassNeverRequires() {
        assertFalse(policy.requires(true, true, 0L, 10_000_000L, 60));
    }

    @Test
    void neverPassedRequires() {
        assertTrue(policy.requires(true, false, 0L, 10_000_000L, 60));
    }

    @Test
    void negativeLastPassRequires() {
        assertTrue(policy.requires(true, false, -5L, 10_000_000L, 60));
    }

    @Test
    void beforeIntervalDoesNotRequire() {
        long now = 100 * MINUTE;
        assertFalse(policy.requires(true, false, now - 59 * MINUTE, now, 60));
    }

    @Test
    void exactlyAtIntervalRequires() {
        long now = 100 * MINUTE;
        assertTrue(policy.requires(true, false, now - 60 * MINUTE, now, 60));
    }

    @Test
    void afterIntervalRequires() {
        long now = 100 * MINUTE;
        assertTrue(policy.requires(true, false, now - 61 * MINUTE, now, 60));
    }

    @Test
    void oneMinuteIntervalWorks() {
        long now = 100 * MINUTE;
        assertFalse(policy.requires(true, false, now - 30_000L, now, 1));
        assertTrue(policy.requires(true, false, now - MINUTE, now, 1));
    }

    @Test
    void zeroIntervalClampsToOneMinute() {
        long now = 100 * MINUTE;
        assertFalse(policy.requires(true, false, now - 1L, now, 0));
        assertTrue(policy.requires(true, false, now - MINUTE, now, 0));
    }

    @Test
    void futureLastPassDoesNotRequire() {
        long now = 100 * MINUTE;
        assertFalse(policy.requires(true, false, now + 5 * MINUTE, now, 60));
    }
}
