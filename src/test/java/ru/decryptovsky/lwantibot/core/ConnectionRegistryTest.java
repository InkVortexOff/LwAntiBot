package ru.decryptovsky.lwantibot.core;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConnectionRegistryTest {

    private static final long FIRST = 111L;
    private static final long SECOND = 222L;

    private final TestClock clock = new TestClock(1_000L);
    private final ConnectionRegistry registry = new ConnectionRegistry(() -> 10, clock, 64);

    @Test
    void countsConnectionsPerIp() {
        registry.connect(FIRST);
        registry.connect(FIRST);
        assertEquals(2, registry.count(FIRST));
        assertEquals(0, registry.count(SECOND));
    }

    @Test
    void slotCheckRespectsLimit() {
        registry.connect(FIRST);
        registry.connect(FIRST);
        assertTrue(registry.hasSlot(FIRST, 3));
        registry.connect(FIRST);
        assertFalse(registry.hasSlot(FIRST, 3));
    }

    @Test
    void limitBelowOneStillAllowsSingleConnection() {
        registry.connect(FIRST);
        assertFalse(registry.hasSlot(FIRST, 0));
    }

    @Test
    void disconnectFreesSlot() {
        registry.connect(FIRST);
        registry.disconnect(FIRST);
        assertEquals(0, registry.count(FIRST));
        assertTrue(registry.hasSlot(FIRST, 1));
    }

    @Test
    void disconnectTwiceDoesNotGoNegative() {
        registry.connect(FIRST);
        registry.disconnect(FIRST);
        registry.disconnect(FIRST);
        assertEquals(0, registry.count(FIRST));
    }

    @Test
    void reconnectCooldownCountsDown() {
        registry.connect(FIRST);
        registry.disconnect(FIRST);
        assertEquals(10, registry.reconnectRemaining(FIRST));
        clock.advance(5_000L);
        assertEquals(5, registry.reconnectRemaining(FIRST));
        clock.advance(5_000L);
        assertEquals(0, registry.reconnectRemaining(FIRST));
        clock.advance(60_000L);
        assertEquals(0, registry.reconnectRemaining(FIRST));
    }

    @Test
    void connectClearsCooldown() {
        registry.connect(FIRST);
        registry.disconnect(FIRST);
        registry.connect(FIRST);
        assertEquals(0, registry.reconnectRemaining(FIRST));
    }

    @Test
    void unknownIpHasNoCooldown() {
        assertEquals(0, registry.reconnectRemaining(SECOND));
    }

    @Test
    void rebuildReplacesCounts() {
        registry.connect(FIRST);
        registry.connect(FIRST);
        registry.rebuild(Map.of(FIRST, 1, SECOND, 2));
        assertEquals(1, registry.count(FIRST));
        assertEquals(2, registry.count(SECOND));
        assertEquals(3, registry.active());
    }

    @Test
    void clearDropsEverything() {
        registry.connect(FIRST);
        registry.disconnect(FIRST);
        registry.clear();
        assertEquals(0, registry.count(FIRST));
        assertEquals(0, registry.active());
        assertEquals(0, registry.reconnectRemaining(FIRST));
    }
}
