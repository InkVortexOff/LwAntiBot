package ru.decryptovsky.lwantibot.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PingLimiterTest {

    private static final long FIRST = 111L;
    private static final long SECOND = 222L;
    private static final long THIRD = 333L;

    @Test
    void perIpLimitWorks() {
        TestClock clock = new TestClock(0L);
        PingLimiter limiter = new PingLimiter(() -> 3, () -> 100, clock, 64);

        assertTrue(limiter.allow(FIRST));
        assertTrue(limiter.allow(FIRST));
        assertTrue(limiter.allow(FIRST));
        assertFalse(limiter.allow(FIRST));
    }

    @Test
    void otherIpStillAllowed() {
        TestClock clock = new TestClock(0L);
        PingLimiter limiter = new PingLimiter(() -> 1, () -> 100, clock, 64);

        assertTrue(limiter.allow(FIRST));
        assertFalse(limiter.allow(FIRST));
        assertTrue(limiter.allow(SECOND));
    }

    @Test
    void windowExpiresAfterMinute() {
        TestClock clock = new TestClock(0L);
        PingLimiter limiter = new PingLimiter(() -> 1, () -> 100, clock, 64);

        assertTrue(limiter.allow(FIRST));
        assertFalse(limiter.allow(FIRST));
        clock.advance(61_000L);
        assertTrue(limiter.allow(FIRST));
    }

    @Test
    void globalLimitBlocksEveryone() {
        TestClock clock = new TestClock(0L);
        PingLimiter limiter = new PingLimiter(() -> 100, () -> 2, clock, 64);

        assertTrue(limiter.allow(FIRST));
        assertTrue(limiter.allow(SECOND));
        assertFalse(limiter.allow(THIRD));
    }

    @Test
    void globalLimitResetsEachSecond() {
        TestClock clock = new TestClock(0L);
        PingLimiter limiter = new PingLimiter(() -> 100, () -> 1, clock, 64);

        assertTrue(limiter.allow(FIRST));
        assertFalse(limiter.allow(SECOND));
        clock.advance(1_000L);
        assertTrue(limiter.allow(SECOND));
    }

    @Test
    void limitsBelowOneAreClamped() {
        TestClock clock = new TestClock(0L);
        PingLimiter limiter = new PingLimiter(() -> 0, () -> 0, clock, 64);

        assertTrue(limiter.allow(FIRST));
        assertFalse(limiter.allow(SECOND));
    }

    @Test
    void countsPerIpAndGlobalRate() {
        TestClock clock = new TestClock(0L);
        PingLimiter limiter = new PingLimiter(() -> 10, () -> 100, clock, 64);

        limiter.allow(FIRST);
        limiter.allow(FIRST);
        assertEquals(2, limiter.countFor(FIRST));
        assertEquals(2, limiter.globalRate());
        assertEquals(0, limiter.countFor(THIRD));
    }

    @Test
    void countExpiresWithMinute() {
        TestClock clock = new TestClock(0L);
        PingLimiter limiter = new PingLimiter(() -> 10, () -> 100, clock, 64);

        limiter.allow(FIRST);
        clock.advance(61_000L);
        assertEquals(0, limiter.countFor(FIRST));
    }

    @Test
    void cleanupKeepsWorkingWhenFull() {
        TestClock clock = new TestClock(0L);
        PingLimiter limiter = new PingLimiter(() -> 10, () -> 1000, clock, 4);

        for (int index = 0; index < 40; index++) {
            limiter.allow(index + 1L);
        }

        limiter.cleanup();
        assertTrue(limiter.allow(999L));
    }
}
