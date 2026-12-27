package ru.decryptovsky.lwantibot.core;

import java.util.Map;
import java.util.function.IntSupplier;
import java.util.function.LongSupplier;

public final class ConnectionRegistry {

    private final IntSupplier cooldownSeconds;
    private final LongSupplier clock;
    private final LongLongMap counts;
    private final LongLongMap lastDisconnect;

    public ConnectionRegistry(IntSupplier cooldownSeconds, LongSupplier clock, int cacheSize) {
        this.cooldownSeconds = cooldownSeconds;
        this.clock = clock;
        this.counts = new LongLongMap(cacheSize);
        this.lastDisconnect = new LongLongMap(cacheSize);
    }

    public int count(long ip) {
        return (int) counts.get(ip, 0L);
    }

    public boolean hasSlot(long ip, int maxConnections) {
        return count(ip) < Math.max(1, maxConnections);
    }

    public void connect(long ip) {
        counts.put(ip, count(ip) + 1);
        lastDisconnect.remove(ip);
    }

    public void disconnect(long ip) {
        int current = count(ip);

        if (current <= 1) {
            counts.remove(ip);
        } else {
            counts.put(ip, current - 1);
        }

        lastDisconnect.put(ip, clock.getAsLong());
    }

    public long reconnectRemaining(long ip) {
        long last = lastDisconnect.get(ip, -1L);

        if (last < 0) {
            return 0;
        }

        long elapsed = (clock.getAsLong() - last) / 1000L;
        return Math.max(0, cooldownSeconds.getAsInt() - elapsed);
    }

    public int active() {
        return counts.sum();
    }

    public void rebuild(Map<Long, Integer> snapshot) {
        counts.clear();
        snapshot.forEach((ip, value) -> counts.put(ip, value));
    }

    public void clear() {
        counts.clear();
        lastDisconnect.clear();
    }
}
