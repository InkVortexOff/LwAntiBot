package ru.decryptovsky.lwantibot.core;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BanPolicyTest {

    private static BanPolicy policy(List<Integer> durations, int threshold) {
        return new BanPolicy(() -> durations, () -> threshold);
    }

    @Test
    void noViolationsNoBan() {
        assertEquals(0, policy(List.of(60, 3600), 1).banDurationSeconds(0));
    }

    @Test
    void firstViolationUsesFirstDuration() {
        assertEquals(60, policy(List.of(60, 3600, 86400), 1).banDurationSeconds(1));
    }

    @Test
    void escalationGoesUp() {
        BanPolicy policy = policy(List.of(60, 3600, 86400), 1);
        assertEquals(60, policy.banDurationSeconds(1));
        assertEquals(3600, policy.banDurationSeconds(2));
        assertEquals(86400, policy.banDurationSeconds(3));
    }

    @Test
    void lastDurationIsClamped() {
        assertEquals(86400, policy(List.of(60, 3600, 86400), 1).banDurationSeconds(99));
    }

    @Test
    void thresholdDelaysBan() {
        BanPolicy policy = policy(List.of(60, 3600), 3);
        assertEquals(0, policy.banDurationSeconds(1));
        assertEquals(0, policy.banDurationSeconds(2));
        assertEquals(60, policy.banDurationSeconds(3));
        assertEquals(3600, policy.banDurationSeconds(4));
    }

    @Test
    void emptyDurationsNeverBan() {
        assertEquals(0, policy(List.of(), 1).banDurationSeconds(5));
    }

    @Test
    void nullDurationsNeverBan() {
        assertEquals(0, policy(null, 1).banDurationSeconds(5));
    }

    @Test
    void negativeDurationIsIgnored() {
        assertEquals(0, policy(List.of(-5, 60), 1).banDurationSeconds(1));
    }

    @Test
    void levelIsOneBasedAndClamped() {
        BanPolicy policy = policy(List.of(60, 3600, 86400), 1);
        assertEquals(1, policy.level(1));
        assertEquals(2, policy.level(2));
        assertEquals(3, policy.level(3));
        assertEquals(3, policy.level(10));
    }

    @Test
    void levelBelowThresholdIsZero() {
        assertEquals(0, policy(List.of(60, 3600), 3).level(2));
    }
}
