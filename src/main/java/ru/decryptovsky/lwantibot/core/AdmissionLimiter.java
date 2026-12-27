package ru.decryptovsky.lwantibot.core;

import java.util.function.IntSupplier;
import java.util.function.LongSupplier;

public final class AdmissionLimiter {

    private final IntSupplier limit;
    private final LongSupplier clock;
    private long second = Long.MIN_VALUE;
    private int admitted;

    public AdmissionLimiter(IntSupplier limit, LongSupplier clock) {
        this.limit = limit;
        this.clock = clock;
    }

    public boolean tryAdmit() {
        long current = clock.getAsLong() / 1000L;

        if (current != second) {
            second = current;
            admitted = 0;
        }

        admitted++;
        return admitted <= Math.max(1, limit.getAsInt());
    }

    public int admitted() {
        return admitted;
    }
}
