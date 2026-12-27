package ru.decryptovsky.lwantibot.core;

import java.util.function.IntSupplier;
import java.util.function.LongSupplier;

public final class PingLimiter {

    private final IntSupplier perIpPerMinute;
    private final IntSupplier globalPerSecond;
    private final LongSupplier clock;
    private final LongLongMap counts;
    private long second = Long.MIN_VALUE;
    private int globalCount;

    public PingLimiter(IntSupplier perIpPerMinute, IntSupplier globalPerSecond, LongSupplier clock, int cacheSize) {
        this.perIpPerMinute = perIpPerMinute;
        this.globalPerSecond = globalPerSecond;
        this.clock = clock;
        this.counts = new LongLongMap(cacheSize);
    }

    public boolean allow(long ipKey) {
        long now = clock.getAsLong();
        long minute = now / 60_000L;
        long stored = counts.get(ipKey, -1L);
        int count = stored != -1L && (stored >>> 32) == minute
                ? (int) (stored & 0xFFFFFFFFL)
                : 0;

        count++;
        counts.put(ipKey, (minute << 32) | (count & 0xFFFFFFFFL));

        long currentSecond = now / 1000L;

        if (currentSecond != second) {
            second = currentSecond;
            globalCount = 0;
        }

        globalCount++;

        return globalCount <= Math.max(1, globalPerSecond.getAsInt())
                && count <= Math.max(1, perIpPerMinute.getAsInt());
    }

    public int globalRate() {
        return globalCount;
    }

    public int countFor(long ipKey) {
        long stored = counts.get(ipKey, -1L);

        if (stored == -1L) {
            return 0;
        }

        long minute = clock.getAsLong() / 60_000L;
        return (stored >>> 32) == minute ? (int) (stored & 0xFFFFFFFFL) : 0;
    }

    public void cleanup() {
        if (counts.isFull()) {
            counts.clear();
        }
    }
}
