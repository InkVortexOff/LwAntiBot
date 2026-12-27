package ru.decryptovsky.lwantibot.core;

import java.util.function.LongSupplier;

final class TestClock implements LongSupplier {

    private long millis;

    TestClock(long start) {
        this.millis = start;
    }

    @Override
    public long getAsLong() {
        return millis;
    }

    void advance(long amount) {
        millis += amount;
    }

    void set(long value) {
        millis = value;
    }
}
