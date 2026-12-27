package ru.decryptovsky.lwantibot.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HandshakePolicyTest {

    private final HandshakePolicy policy = new HandshakePolicy("^[A-Za-z0-9_]{3,16}$");

    @Test
    void protocolCheckDisabledWhenBothBoundsZero() {
        assertFalse(policy.badProtocol(0, 0, 0));
        assertFalse(policy.badProtocol(-5, 0, 0));
    }

    @Test
    void zeroVersionRejectedWhenBoundsActive() {
        assertTrue(policy.badProtocol(0, 0, 2000));
        assertTrue(policy.badProtocol(-1, 700, 800));
    }

    @Test
    void versionInsideBoundsAccepted() {
        assertFalse(policy.badProtocol(767, 700, 800));
        assertFalse(policy.badProtocol(700, 700, 800));
        assertFalse(policy.badProtocol(800, 700, 800));
    }

    @Test
    void versionOutsideBoundsRejected() {
        assertTrue(policy.badProtocol(699, 700, 800));
        assertTrue(policy.badProtocol(801, 700, 800));
    }

    @Test
    void onlyMinBoundIsEnforced() {
        assertTrue(policy.badProtocol(10, 700, 0));
        assertFalse(policy.badProtocol(5000, 700, 0));
    }

    @Test
    void onlyMaxBoundIsEnforced() {
        assertTrue(policy.badProtocol(9000, 0, 800));
        assertFalse(policy.badProtocol(1, 0, 800));
    }

    @Test
    void hostnameLengthBoundary() {
        String exact = "a".repeat(255);
        assertFalse(policy.badHostname(exact, 255, true));
        assertTrue(policy.badHostname(exact + "a", 255, true));
    }

    @Test
    void hostnameEmptyHandling() {
        assertFalse(policy.badHostname(null, 255, true));
        assertFalse(policy.badHostname("", 255, true));
        assertTrue(policy.badHostname(null, 255, false));
        assertTrue(policy.badHostname("", 255, false));
    }

    @Test
    void hostnameWithControlCharactersRejected() {
        assertTrue(policy.badHostname("play.example.com\n", 255, true));
        assertTrue(policy.badHostname("play\r.example.com", 255, true));
        assertTrue(policy.badHostname("play\0.example.com", 255, true));
    }

    @Test
    void hostnameWithPortAndDotsAccepted() {
        assertFalse(policy.badHostname("mc.example.ru:25565", 255, true));
        assertFalse(policy.badHostname("localhost", 255, true));
    }

    @Test
    void zeroLengthBoundIsTreatedAsOne() {
        assertFalse(policy.badHostname("a", 0, true));
        assertTrue(policy.badHostname("ab", 0, true));
    }

    @Test
    void nicknameValidAccepted() {
        assertFalse(policy.badNickname("Steve_1"));
        assertFalse(policy.badNickname("abc"));
        assertFalse(policy.badNickname("A".repeat(16)));
    }

    @Test
    void nicknameInvalidRejected() {
        assertTrue(policy.badNickname(null));
        assertTrue(policy.badNickname(""));
        assertTrue(policy.badNickname("ab"));
        assertTrue(policy.badNickname("A".repeat(17)));
        assertTrue(policy.badNickname("bad name"));
        assertTrue(policy.badNickname("ник"));
        assertTrue(policy.badNickname("drop;table"));
    }

    @Test
    void brokenRegexFallsBackToDefault() {
        HandshakePolicy broken = new HandshakePolicy("[unclosed");

        assertFalse(broken.badNickname("Valid_1"));
        assertTrue(broken.badNickname("no"));
        assertTrue(broken.badNickname("with space"));
    }

    @Test
    void customRegexIsUsed() {
        HandshakePolicy custom = new HandshakePolicy("^[\\p{L}0-9_]{2,32}$");

        assertFalse(custom.badNickname("Ник"));
        assertTrue(custom.badNickname("x"));
    }
}
