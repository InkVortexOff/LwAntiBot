package ru.decryptovsky.lwantibot.core;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SpamMatcherTest {

    private final SpamMatcher matcher = new SpamMatcher();

    @Test
    void matchesContainedText() {
        assertTrue(matcher.matches("Disconnecting /1.2.3.4:5555", List.of("Disconnecting /")));
    }

    @Test
    void matchIsCaseInsensitive() {
        assertTrue(matcher.matches("LOST CONNECTION", List.of("lost connection")));
    }

    @Test
    void unrelatedMessageDoesNotMatch() {
        assertFalse(matcher.matches("Player joined the game", List.of("Disconnecting /")));
    }

    @Test
    void emptyPatternListNeverMatches() {
        assertFalse(matcher.matches("Disconnecting /1.2.3.4", List.of()));
    }

    @Test
    void nullMessageDoesNotMatch() {
        assertFalse(matcher.matches(null, List.of("x")));
    }

    @Test
    void nullPatternsDoNotMatch() {
        assertFalse(matcher.matches("text", null));
    }

    @Test
    void blankPatternsIgnored() {
        assertFalse(matcher.matches("text", Arrays.asList("", "   ", null)));
    }

    @Test
    void anyPatternMatches() {
        assertTrue(matcher.matches("handshake failed", List.of("Disconnecting /", "handshake")));
    }
}
