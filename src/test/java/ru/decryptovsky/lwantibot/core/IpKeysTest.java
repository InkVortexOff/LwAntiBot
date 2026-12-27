package ru.decryptovsky.lwantibot.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class IpKeysTest {

    @Test
    void sameStringGivesSameKey() {
        assertEquals(IpKeys.of("1.2.3.4"), IpKeys.of("1.2.3.4"));
    }

    @Test
    void differentStringsGiveDifferentKeys() {
        assertNotEquals(IpKeys.of("1.2.3.4"), IpKeys.of("1.2.3.5"));
    }

    @Test
    void nullAndEmptyGiveZero() {
        assertEquals(0L, IpKeys.of((String) null));
        assertEquals(0L, IpKeys.of(""));
    }

    @Test
    void hashIsStableAcrossCalls() {
        long first = IpKeys.of("255.255.255.255");
        long second = IpKeys.of("255.255.255.255");
        assertEquals(first, second);
        assertTrue(first != 0L);
    }
}
