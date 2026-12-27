package ru.decryptovsky.lwantibot.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PingCheckTest {

    private static final long FIRST = 111L;
    private static final long SECOND = 222L;

    private final TestClock clock = new TestClock(0L);
    private final PingCheck check = new PingCheck(clock, 64);

    @Test
    void unknownIpHasNoPing() {
        assertFalse(check.hasRecentPing(FIRST, 300));
    }

    @Test
    void recordedPingIsRecent() {
        check.recordPing(FIRST);
        assertTrue(check.hasRecentPing(FIRST, 300));
    }

    @Test
    void oldPingExpires() {
        check.recordPing(FIRST);
        clock.advance(301_000L);
        assertFalse(check.hasRecentPing(FIRST, 300));
    }

    @Test
    void pingExactlyAtBoundaryIsStillRecent() {
        check.recordPing(FIRST);
        clock.advance(300_000L);
        assertTrue(check.hasRecentPing(FIRST, 300));
    }

    @Test
    void otherIpUnaffected() {
        check.recordPing(FIRST);
        assertFalse(check.hasRecentPing(SECOND, 300));
    }

    @Test
    void trustWorksWithinTtl() {
        check.trust(FIRST);
        assertTrue(check.isTrusted(FIRST, 60));
    }

    @Test
    void trustExpires() {
        check.trust(FIRST);
        clock.advance(61 * 60_000L);
        assertFalse(check.isTrusted(FIRST, 60));
    }

    @Test
    void unknownIpNotTrusted() {
        assertFalse(check.isTrusted(SECOND, 60));
    }

    @Test
    void cleanupKeepsCachesUsable() {
        check.recordPing(FIRST);
        check.trust(FIRST);
        check.cleanup(15 * 60_000L, 60 * 60_000L);
        assertTrue(check.hasRecentPing(FIRST, 300));
        assertTrue(check.isTrusted(FIRST, 60));
    }
}
