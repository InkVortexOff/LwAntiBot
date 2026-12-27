package ru.decryptovsky.lwantibot.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PacketCountersTest {

    private static final long SECOND = 1_700_000_000L;

    @Test
    void allowsUpToLimit() {
        PacketCounters counters = new PacketCounters();

        assertTrue(counters.allow(PacketCounters.Category.MOVEMENT, SECOND, 3));
        assertTrue(counters.allow(PacketCounters.Category.MOVEMENT, SECOND, 3));
        assertTrue(counters.allow(PacketCounters.Category.MOVEMENT, SECOND, 3));
        assertFalse(counters.allow(PacketCounters.Category.MOVEMENT, SECOND, 3));
        assertFalse(counters.allow(PacketCounters.Category.MOVEMENT, SECOND, 3));
    }

    @Test
    void resetsOnNextSecond() {
        PacketCounters counters = new PacketCounters();

        assertTrue(counters.allow(PacketCounters.Category.CHAT, SECOND, 1));
        assertFalse(counters.allow(PacketCounters.Category.CHAT, SECOND, 1));
        assertTrue(counters.allow(PacketCounters.Category.CHAT, SECOND + 1, 1));
    }

    @Test
    void categoriesCountedSeparately() {
        PacketCounters counters = new PacketCounters();

        assertTrue(counters.allow(PacketCounters.Category.CHAT, SECOND, 1));
        assertTrue(counters.allow(PacketCounters.Category.MOVEMENT, SECOND, 1));
        assertTrue(counters.allow(PacketCounters.Category.TAB, SECOND, 1));
        assertFalse(counters.allow(PacketCounters.Category.CHAT, SECOND, 1));
    }

    @Test
    void zeroLimitBehavesAsOne() {
        PacketCounters counters = new PacketCounters();

        assertTrue(counters.allow(PacketCounters.Category.INVENTORY, SECOND, 0));
        assertFalse(counters.allow(PacketCounters.Category.INVENTORY, SECOND, 0));
    }

    @Test
    void negativeLimitBehavesAsOne() {
        PacketCounters counters = new PacketCounters();

        assertTrue(counters.allow(PacketCounters.Category.ANIMATION, SECOND, -10));
        assertFalse(counters.allow(PacketCounters.Category.ANIMATION, SECOND, -10));
    }

    @Test
    void violationsAccumulateAndReset() {
        PacketCounters counters = new PacketCounters();

        assertEquals(0, counters.violations());
        assertEquals(1, counters.addViolation());
        assertEquals(2, counters.addViolation());
        assertEquals(2, counters.violations());
        counters.resetViolations();
        assertEquals(0, counters.violations());
    }

    @Test
    void timeGoingBackwardsStartsNewWindow() {
        PacketCounters counters = new PacketCounters();

        assertTrue(counters.allow(PacketCounters.Category.MOVEMENT, SECOND, 1));
        assertFalse(counters.allow(PacketCounters.Category.MOVEMENT, SECOND, 1));
        assertTrue(counters.allow(PacketCounters.Category.MOVEMENT, SECOND - 1, 1));
    }
}
