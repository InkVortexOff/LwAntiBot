package ru.decryptovsky.lwantibot.core;

import java.util.function.LongSupplier;

public final class PingCheck {

    private final LongSupplier clock;
    private final LongLongMap lastPing;
    private final LongLongMap trusted;

    public PingCheck(LongSupplier clock, int cacheSize) {
        this.clock = clock;
        this.lastPing = new LongLongMap(cacheSize);
        this.trusted = new LongLongMap(cacheSize);
    }

    public void recordPing(long ip) {
        lastPing.put(ip, clock.getAsLong());
    }

    public boolean hasRecentPing(long ip, int windowSeconds) {
        long time = lastPing.get(ip, -1L);

        if (time < 0) {
            return false;
        }

        return clock.getAsLong() - time <= Math.max(1, windowSeconds) * 1000L;
    }

    public void trust(long ip) {
        trusted.put(ip, clock.getAsLong());
    }

    public boolean isTrusted(long ip, int ttlMinutes) {
        long time = trusted.get(ip, -1L);

        if (time < 0) {
            return false;
        }

        return clock.getAsLong() - time <= Math.max(1, ttlMinutes) * 60_000L;
    }

    public void cleanup(long pingTtlMillis, long trustTtlMillis) {
        if (lastPing.isFull()) {
            lastPing.clear();
        }

        if (trusted.isFull()) {
            trusted.clear();
        }
    }
}
