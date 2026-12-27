package ru.decryptovsky.lwantibot.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AdmissionLimiterTest {

    @Test
    void admitsUpToLimit() {
        TestClock clock = new TestClock(1_000L);
        AdmissionLimiter limiter = new AdmissionLimiter(() -> 3, clock);

        assertTrue(limiter.tryAdmit());
        assertTrue(limiter.tryAdmit());
        assertTrue(limiter.tryAdmit());
        assertFalse(limiter.tryAdmit());
    }

    @Test
    void resetsEverySecond() {
        TestClock clock = new TestClock(1_000L);
        AdmissionLimiter limiter = new AdmissionLimiter(() -> 1, clock);

        assertTrue(limiter.tryAdmit());
        assertFalse(limiter.tryAdmit());
        clock.advance(1_000L);
        assertTrue(limiter.tryAdmit());
    }

    @Test
    void limitBelowOneIsClampedToSingleAdmission() {
        TestClock clock = new TestClock(0L);
        AdmissionLimiter limiter = new AdmissionLimiter(() -> 0, clock);

        assertTrue(limiter.tryAdmit());
        assertFalse(limiter.tryAdmit());
    }

    @Test
    void countsAdmissionsInsideWindow() {
        TestClock clock = new TestClock(5_000L);
        AdmissionLimiter limiter = new AdmissionLimiter(() -> 10, clock);

        limiter.tryAdmit();
        limiter.tryAdmit();
        assertEquals(2, limiter.admitted());
        clock.advance(1_000L);
        limiter.tryAdmit();
        assertEquals(1, limiter.admitted());
    }
}
